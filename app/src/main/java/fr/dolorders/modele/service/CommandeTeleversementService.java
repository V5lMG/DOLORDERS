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
        void onTermine();
        void onErreur(Commande commande, String message, Runnable onIgnore);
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
                    executerEtape2(commande, idCommande, true, liste, index, listener);
                },
                error -> {
                    executerEtape2(commande, 0, false, liste, index, listener);
                }
        );
    }

    private void executerEtape2(Commande commande, int idCommandeErp, boolean etape1Ok, List<Commande> liste, int index, OnSyncListener listener) {
        List<LigneCommande> lignes = commande.getLignes();

        envoyerLignesVersModuleCustom(commande, lignes, 0, idCommandeErp, etape1Ok, success -> {
            // La commande est supprimée localement si l'étape 2 (historique) a réussi,
            // peu importe si l'étape 1 a fonctionné ou non.
            commandeService.supprimerCommande(commande);
            listener.onProgress(index + 1, liste.size());
            traiterProchaineCommande(liste, index + 1, listener);
        }, error -> {
            // --- AFFICHAGE DÉTAILLÉ DES ERREURS DANS LES LOGS ---
            Log.e(TAG, "❌ ERREUR API DOLIBARR (Custom)");

            if (error.networkResponse != null) {
                int statusCode = error.networkResponse.statusCode;
                Log.e(TAG, "⚠️ Code HTTP : " + statusCode);

                try {
                    String errorBody = new String(error.networkResponse.data, "UTF-8");
                    Log.e(TAG, "💬 Message Serveur : " + errorBody);
                } catch (Exception e) {
                    Log.e(TAG, "Impossible de lire le corps de l'erreur.");
                }
            } else {
                Log.e(TAG, "⚠️ Erreur réseau locale (Timeout, DNS, etc.) : " + error.getMessage());
            }

            int code = (error.networkResponse != null) ? error.networkResponse.statusCode : 0;
            listener.onErreur(commande, "Erreur code : " + code, () -> {
                listener.onProgress(index + 1, liste.size());
                traiterProchaineCommande(liste, index + 1, listener);
            });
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

        Log.d(TAG, "📤 Tentative d'envoi Historique vers : " + url);
        Log.d(TAG, "📤 Body envoyé : " + body);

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

        Log.d(TAG, "📤 Tentative d'envoi Natif vers : " + url);
        Log.d(TAG, "📤 Body envoyé : " + body);

        StringRequest req = new StringRequest(Request.Method.POST, url,
                resp -> {
                    try {
                        // Nettoyage agressif : on ne garde que les chiffres à la toute fin de la réponse
                        // car Dolibarr affiche ses warnings puis l'ID à la fin
                        String cleanResp = resp.replaceAll("<[^>]*>", "").trim();

                        // Regex qui cherche le dernier nombre dans la chaîne
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)$").matcher(cleanResp);

                        if (m.find()) {
                            int idFinal = Integer.parseInt(m.group(1));
                            success.onResponse(idFinal);
                        } else {
                            Log.e(TAG, "❌ Aucun ID trouvé dans : " + cleanResp);
                            error.onErrorResponse(new VolleyError("ID non trouvé"));
                        }
                    } catch (Exception e) {
                        error.onErrorResponse(new VolleyError(e.getMessage()));
                    }
                },
                err -> {
                    // --- AFFICHAGE DÉTAILLÉ DES ERREURS DANS LES LOGS ---
                    Log.e(TAG, "❌ ERREUR API DOLIBARR (Native)");

                    if (err.networkResponse != null) {
                        int statusCode = err.networkResponse.statusCode;
                        Log.e(TAG, "⚠️ Code HTTP : " + statusCode);

                        try {
                            String errorBody = new String(err.networkResponse.data, "UTF-8");
                            Log.e(TAG, "💬 Message Serveur : " + errorBody);
                        } catch (Exception e) {
                            Log.e(TAG, "Impossible de lire le corps de l'erreur.");
                        }
                    } else {
                        Log.e(TAG, "⚠️ Erreur réseau locale (Timeout, DNS, etc.) : " + err.getMessage());
                    }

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

        // Optionnel : Augmenter le timeout si Dolibarr est lent à répondre
        req.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                10000, // 10 secondes
                0,     // Pas de tentatives automatiques pour éviter les doublons de commande
                1.0f));

        getFileRequete().add(req);
    }

    /**
     * Tente de résoudre le socid réel (Dolibarr) à partir du nom du client
     * présent dans la commande en cherchant dans les clients importés.
     */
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


    // --- Les méthodes de préparation JSON restent identiques mais avec un log possible ---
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

                // Champs de sécurité...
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
            json.put("id_client", etape1Ok ? resoudreSocid(c) : "");
            json.put("id_commande", idErp == 0 ? "" : String.valueOf(idErp));
            json.put("nom_client", c.getNomClient());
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
