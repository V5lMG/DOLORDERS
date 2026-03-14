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

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

public class CommandeTeleversementService {

    private static final String TAG = "CommandeTeleversement";

    private final Context appContext;
    private final ApiService apiService;
    private final PreferenceService preferenceService;
    private final CommandeService commandeService;
    private final ClientStockage clientStockage;
    private RequestQueue fileRequete;

    public CommandeTeleversementService(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = new ApiService(context);
        this.preferenceService = new PreferenceService(context);
        this.commandeService = new CommandeService(context);
        this.clientStockage = new ClientStockage(context, "clients_local.json", "clients_importe.json");
    }

    public interface OnSyncListener {
        void onProgress(int actuel, int total);
        void onTermine(Map<Commande, String> erreurs);
        void onClientInexistant(Commande commande, Runnable onComplete);
    }

    public void lancerSynchronisation(List<Commande> commandes, OnSyncListener listener) {
        if (commandes == null || commandes.isEmpty()) {
            listener.onTermine(new HashMap<>());
            return;
        }
        traiterProchaineCommande(commandes, 0, listener, new HashMap<>());
    }

    private void traiterProchaineCommande(List<Commande> liste, int index, OnSyncListener listener, Map<Commande, String> erreurs) {
        if (index >= liste.size()) {
            listener.onTermine(erreurs);
            return;
        }

        Commande commande = liste.get(index);
        Runnable actionSuivante = () -> traiterProchaineCommande(liste, index + 1, listener, erreurs);

        envoyerCommandeNative(commande,
                idCommande -> {
                    executerEtape2(commande, idCommande, true, liste, index, listener, erreurs);
                },
                error -> {
                    if (estErreurClientInexistant(error)) {
                        listener.onClientInexistant(commande, actionSuivante);
                    } else {
                        // Pour toute autre erreur de l'étape 1, on stocke et on continue.
                        erreurs.put(commande, apiService.messageLisibleVolley("API Native", error));
                        listener.onProgress(index + 1, liste.size());
                        actionSuivante.run();
                    }
                }
        );
    }

    private void executerEtape2(Commande commande, int idCommandeErp, boolean etape1Ok, List<Commande> liste, int index, OnSyncListener listener, Map<Commande, String> erreurs) {
        List<LigneCommande> lignes = commande.getLignes();
        Runnable actionSuivante = () -> traiterProchaineCommande(liste, index + 1, listener, erreurs);

        envoyerLignesVersModuleCustom(commande, lignes, 0, idCommandeErp, etape1Ok, success -> {
            commandeService.supprimerCommande(commande);
            listener.onProgress(index + 1, liste.size());
            actionSuivante.run();
        }, error -> {
            erreurs.put(commande, apiService.messageLisibleVolley("API Custom", error));
            listener.onProgress(index + 1, liste.size());
            actionSuivante.run();
        });
    }

    /**
     * Tente de deviner si une erreur Volley est due à un client (socid) non trouvé sur Dolibarr.
     * C'est une heuristique basée sur les retours courants de l'API.
     * @param error L'erreur retournée par Volley.
     * @return true si l'erreur semble être un client inconnu.
     */
    private boolean estErreurClientInexistant(VolleyError error) {
        if (error.networkResponse != null) {
            // Un code 404 est le signe le plus probable
            if (error.networkResponse.statusCode == 404) {
                return true;
            }
            // Parfois, un mauvais ID peut causer une erreur 500 ou 400 avec un message spécifique
            if (error.networkResponse.data != null) {
                String body = new String(error.networkResponse.data, StandardCharsets.UTF_8).toLowerCase();
                return body.contains("socid") || body.contains("not found") || body.contains("thirdparty");
            }
        }
        return false;
    }


    private void envoyerLignesVersModuleCustom(Commande cmd, List<LigneCommande> lignes, int idx, int idErp, boolean etape1Ok, Response.Listener<Boolean> cb, Response.ErrorListener err) {
        if (idx >= lignes.size()) {
            cb.onResponse(true);
            return;
        }

        LigneCommande ligne = lignes.get(idx);
        String url = buildUrl(preferenceService.getUrlCourante(), "dolordersapi/dol_commandes");
        JSONObject body = preparerJsonHistorique(cmd, ligne, idErp, etape1Ok);

        Log.d(TAG, "📤 Tentative d'envoi Historique vers : " + url);
        Log.d(TAG, "📤 Body envoyé : " + body);

        StringRequest req = new StringRequest(Request.Method.POST, url,
                resp -> {
                    envoyerLignesVersModuleCustom(cmd, lignes, idx + 1, idErp, etape1Ok, cb, err);
                },
                err::onErrorResponse) {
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

        Log.d(TAG, "📤 Tentative d'envoi Natif vers : " + url);
        Log.d(TAG, "📤 Body envoyé : " + body);

        StringRequest req = new StringRequest(Request.Method.POST, url,
                resp -> {
                    try {
                        String cleanResp = resp.replaceAll("<[^>]*>", "").trim();
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)$").matcher(cleanResp);

                        if (m.find()) {
                            int idFinal = Integer.parseInt(Objects.requireNonNull(m.group(1)));
                            cmd.setTmsRemontee(DateUtilitaire.getMaintenantDate());
                            success.onResponse(idFinal);
                        } else {
                            Log.e(TAG, "❌ Aucun ID trouvé dans : " + cleanResp);
                            error.onErrorResponse(new VolleyError("ID non trouvé dans la réponse: " + cleanResp));
                        }
                    } catch (Exception e) {
                        error.onErrorResponse(new VolleyError(e.getMessage()));
                    }
                },
                error) {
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

        req.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                10000,
                0,
                1.0f));

        getFileRequete().add(req);
    }

    private String resoudreSocid(Commande c) {
        String idFinal = c.getIdClient();
        try {
            List<Client> importes = clientStockage.recupererListeImportee();
            for (Client cl : importes) {
                if (cl.getNom() != null && cl.getNom().equalsIgnoreCase(c.getNomClient())) {
                    Log.d(TAG, "✅ Résolution socid : " + c.getNomClient() + " -> " + cl.getId());
                    return cl.getId();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Erreur résolution socid pour " + c.getNomClient(), e);
        }
        return idFinal;
    }

    private JSONObject preparerJsonNative(Commande c) {
        JSONObject json = new JSONObject();
        try {
            json.put("socid", resoudreSocid(c));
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
            String nomAafficher = (resoudreSocid(c) != null && !resoudreSocid(c).isEmpty()) ? resoudreSocid(c) : c.getNomClient();
            json.put("ref", "HIST-" + (System.currentTimeMillis()/1000) + "-" + idErp);
            json.put("id_client", etape1Ok ? resoudreSocid(c) : "");
            json.put("id_commande", idErp == 0 ? "" : String.valueOf(idErp));
            json.put("nom_client", nomAafficher);
            json.put("date_commande", c.getDateCommande());
            json.put("code_article", l.getArticle().getId());
            json.put("product_ref", l.getArticle().getRef());
            json.put("libelle_article", l.getArticle().getLabel());
            json.put("quantite_commande", l.getQuantite());
            json.put("prix_unitaire", l.getPrixUnitaire());
            json.put("remise", l.getPourcentageRemise());
            json.put("date_saisie", c.getTmsRemontee());
            json.put("date_creation", l.getTmsSaisie());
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
