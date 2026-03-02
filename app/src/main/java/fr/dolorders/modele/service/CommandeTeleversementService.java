package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;

import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;

public class CommandeTeleversementService {

    private static final String TAG = "COMMANDE_SYNC";
    private final Context appContext;
    private final ApiService apiService;
    private final PreferenceService preferenceService;
    private final CommandeService commandeService;
    private RequestQueue fileRequete;

    public CommandeTeleversementService(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = new ApiService(context);
        this.preferenceService = new PreferenceService(context);
        this.commandeService = new CommandeService(context);
    }

    public interface OnSyncListener {
        void onProgress(int actuel, int total);
        void onTermine();
        /**
         * Appelé lors d'une erreur critique (serveur, réseau, etc.)
         * @param commande La commande en échec
         * @param message Message d'erreur lisible
         * @param onIgnore Action pour supprimer la commande locale et passer à la suivante
         */
        void onErreur(Commande commande, String message, Runnable onIgnore);
        /**
         * Appelé spécifiquement lorsqu'un client n'existe plus sur Dolibarr (404).
         */
        void onClientInexistant(Commande commande, Runnable onComplete);
    }

    public void lancerSynchronisation(List<Commande> commandes, OnSyncListener listener) {
        if (commandes == null || commandes.isEmpty()) {
            listener.onTermine();
            return;
        }
        traiterProchaineCommande(commandes, 0, listener);
    }

    private void traiterProchaineCommande(List<Commande> liste, int index, OnSyncListener listener) {
        if (index >= liste.size()) {
            listener.onTermine();
            return;
        }

        Commande commande = liste.get(index);

        envoyerCommandeNative(commande,
                idCommande -> {
                    executerEtape2(commande, idCommande, true, false, liste, index, listener);
                },
                error -> {
                    // Si 404 : Le client (socid) n'existe probablement plus dans Dolibarr
                    if (error.networkResponse != null && error.networkResponse.statusCode == 404) {
                        listener.onClientInexistant(commande, () -> {
                            // On passe à l'étape 2 (historique) avec forceSuppression=true
                            executerEtape2(commande, 0, false, true, liste, index, listener);
                        });
                    } else {
                        // Pour les autres erreurs (dont 500), on permet à l'utilisateur de décider via onErreur
                        String detail = apiService.messageLisibleVolley("Serveur Dolibarr", error);
                        listener.onErreur(commande, detail, () -> {
                            // Si l'utilisateur choisit d'ignorer/supprimer, on tente quand même l'historique (étape 2)
                            // et on force la suppression locale pour continuer la boucle.
                            executerEtape2(commande, 0, false, true, liste, index, listener);
                        });
                    }
                }
        );
    }

    private void executerEtape2(Commande commande, int idCommandeErp, boolean etape1Ok, boolean forceSuppression, List<Commande> liste, int index, OnSyncListener listener) {
        List<LigneCommande> lignes = commande.getLignes();

        envoyerLignesVersModuleCustom(commande, lignes, 0, idCommandeErp, etape1Ok, success -> {
            if (etape1Ok || forceSuppression) {
                commandeService.supprimerCommande(commande);
            }
            listener.onProgress(index + 1, liste.size());
            traiterProchaineCommande(liste, index + 1, listener);
        }, error -> {
            String detail = apiService.messageLisibleVolley("Module Historique", error);
            // Si l'étape 2 (historique) échoue aussi, on notifie l'erreur
            listener.onErreur(commande, detail, null); // null car on arrête tout si l'historique échoue
        });
    }

    private void envoyerLignesVersModuleCustom(Commande cmd, List<LigneCommande> lignes, int idx, int idErp, boolean etape1Ok, Response.Listener<Boolean> cb, Response.ErrorListener err) {
        if (idx >= lignes.size()) {
            cb.onResponse(true);
            return;
        }

        LigneCommande ligne = lignes.get(idx);
        String url = buildUrl(preferenceService.getUrlCourante(), "dolordersapi/dol_commandes");
        JSONObject body = preparerJsonHistorique(cmd, ligne, idErp, etape1Ok);

        StringRequest req = new StringRequest(Request.Method.POST, url,
                resp -> {
                    envoyerLignesVersModuleCustom(cmd, lignes, idx + 1, idErp, etape1Ok, cb, err);
                },
                error -> {
                    err.onErrorResponse(error);
                }) {
            @Override
            public byte[] getBody() { return body.toString().getBytes(); }
            @Override
            public String getBodyContentType() { return "application/json; charset=utf-8"; }
            @Override
            public Map<String, String> getHeaders() { return apiService.buildDolibarrHeaders(preferenceService.getToken()); }
        };
        getFileRequete().add(req);
    }

    private void envoyerCommandeNative(Commande cmd, Response.Listener<Integer> success, Response.ErrorListener error) {
        String url = buildUrl(preferenceService.getUrlCourante(), "orders");
        JSONObject body = preparerJsonNative(cmd);

        StringRequest req = new StringRequest(Request.Method.POST, url,
                resp -> {
                    try {
                        String cleanResp = resp.replaceAll("<[^>]*>", "").trim();
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)$").matcher(cleanResp);

                        if (m.find()) {
                            int idFinal = Integer.parseInt(m.group(1));
                            success.onResponse(idFinal);
                        } else {
                            error.onErrorResponse(new VolleyError("ID non trouvé"));
                        }
                    } catch (Exception e) {
                        error.onErrorResponse(new VolleyError(e.getMessage()));
                    }
                },
                err -> {
                    error.onErrorResponse(err);
                }) {
            @Override
            public byte[] getBody() {
                return body.toString().getBytes();
            }
            @Override
            public String getBodyContentType() {
                return "application/json; charset=utf-8";
            }
            @Override
            public Map<String, String> getHeaders() {
                return apiService.buildDolibarrHeaders(preferenceService.getToken());
            }
        };

        req.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(10000, 0, 1.0f));
        getFileRequete().add(req);
    }


    private JSONObject preparerJsonNative(Commande c) {
        JSONObject json = new JSONObject();
        try {
            json.put("socid", c.getIdClient());
            json.put("date", System.currentTimeMillis() / 1000L);
            json.put("type", "0");
            JSONArray lines = new JSONArray();
            for (LigneCommande l : c.getLignes()) {
                JSONObject line = new JSONObject();
                line.put("fk_product", l.getArticle().getId());
                line.put("qty", l.getQuantite());
                line.put("subprice", l.getPrixUnitaire());
                line.put("tva_tx", l.getArticle().getTvaTx());
                line.put("remise_percent", l.getPourcentageRemise());
                line.put("id", "auto");
                line.put("product_type", "0");
                line.put("desc", "");
                line.put("vat_src_code", "");
                line.put("localtax1_tx", "0");
                line.put("localtax2_tx", "0");
                line.put("info_bits", "0");
                line.put("rang", "0");
                line.put("special_code", "0");
                line.put("pa_ht", "0");
                line.put("label", "");
                line.put("array_options", new JSONArray());
                lines.put(line);
            }
            json.put("lines", lines);
        } catch (JSONException e) {
            Log.e(TAG, "Erreur JSON : ", e);
        }
        return json;
    }

    private JSONObject preparerJsonHistorique(Commande c, LigneCommande l, int idErp, boolean etape1Ok) {
        JSONObject json = new JSONObject();
        try {
            json.put("ref", "HIST-" + (System.currentTimeMillis()/1000) + "-" + idErp);
            json.put("id_client", c.getIdClient());
            json.put("nom_client", c.getNomClient());
            json.put("id_commande", idErp == 0 ? "" : String.valueOf(idErp));
            json.put("date_commande", System.currentTimeMillis() / 1000L);
            json.put("code_article", l.getArticle().getId());
            json.put("product_ref", l.getArticle().getRef());
            json.put("libelle_article", l.getArticle().getLabel());
            json.put("quantite_commande", l.getQuantite());
            json.put("prix_unitaire", l.getPrixUnitaire());
            json.put("remise", l.getPourcentageRemise());
            json.put("date_saisie", System.currentTimeMillis() / 1000L);
            json.put("date_creation", System.currentTimeMillis() / 1000L);
            json.put("fk_user_saisie", c.getFkUserSaisie());
            json.put("maj_effectue", etape1Ok ? "1" : "0");
        } catch (JSONException e) {
            Log.e(TAG, "Erreur JSON : ", e);
        }
        return json;
    }

    private String buildUrl(String baseUrl, String path) {
        return Uri.parse(apiService.nettoyerBaseUrl(baseUrl))
                .buildUpon().appendEncodedPath(path).build().toString();
    }

    private RequestQueue getFileRequete() {
        if (fileRequete == null) fileRequete = Volley.newRequestQueue(appContext);
        return fileRequete;
    }
}