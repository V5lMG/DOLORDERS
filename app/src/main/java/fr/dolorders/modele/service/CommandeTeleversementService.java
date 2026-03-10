package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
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

        // Mise à jour de l'ID client avant envoi (si le client vient d'être synchronisé)
        mettreAJourIdClient(commande);

        // Étape 1 : Vérifier si le client existe dans Dolibarr
        verifierExistenceClient(commande,
                existe -> {
                    if (existe) {
                        // Étape 2 : Envoyer la commande dans le module natif
                        envoyerRequeteCommande(commande,
                                success -> {
                                    // Étape 3 : Envoyer dans DolOrders (Succès natif)
                                    envoyerDansDolOrders(commande, true, null,
                                            res -> {
                                                commandeService.supprimerCommande(commande);
                                                listener.onProgress(index + 1, liste.size());
                                                traiterProchaineCommande(liste, index + 1, listener);
                                            },
                                            err -> {
                                                // On ignore l'erreur DolOrders si le natif est passé
                                                commandeService.supprimerCommande(commande);
                                                listener.onProgress(index + 1, liste.size());
                                                traiterProchaineCommande(liste, index + 1, listener);
                                            });
                                },
                                error -> {
                                    String detail = apiService.messageLisibleVolley("Erreur envoi commande", error);
                                    listener.onErreur(commande, detail, () -> traiterProchaineCommande(liste, index + 1, listener));
                                }
                        );
                    } else {
                        // Client introuvable dans Dolibarr -> On ajoute quand même dans DolOrders avant suppression locale
                        envoyerDansDolOrders(commande, false, null,
                                res -> listener.onClientInexistant(commande, () -> traiterProchaineCommande(liste, index + 1, listener)),
                                err -> listener.onClientInexistant(commande, () -> traiterProchaineCommande(liste, index + 1, listener))
                        );
                    }
                },
                error -> {
                    String detail = apiService.messageLisibleVolley("Erreur vérification client", error);
                    listener.onErreur(commande, detail, () -> traiterProchaineCommande(liste, index + 1, listener));
                }
        );
    }

    /**
     * Tente de retrouver le socid final du client dans le cache des importés.
     * Utile si le client a été créé localement et synchronisé juste avant.
     */
    private void mettreAJourIdClient(Commande commande) {
        try {
            List<Client> importes = clientStockage.recupererListeImportee();
            for (Client c : importes) {
                // On compare par nom si l'ID local est temporaire
                if (c.getNom().equalsIgnoreCase(commande.getNomClient())) {
                    commande.setIdClient(c.getId());
                    break;
                }
            }
        } catch (Exception e) {
            Log.e("SYNC_ORDER", "Erreur lors de la mise à jour de l'ID client", e);
        }
    }

    private void verifierExistenceClient(Commande commande, Response.Listener<Boolean> listener, Response.ErrorListener errorListener) {
        String url = buildUrl(preferenceService.getUrlCourante(), "thirdparties/" + commande.getIdClient());

        StringRequest requete = new StringRequest(Request.Method.GET, url,
                response -> listener.onResponse(true),
                error -> {
                    if (error.networkResponse != null && error.networkResponse.statusCode == 404) {
                        listener.onResponse(false);
                    } else {
                        errorListener.onErrorResponse(error);
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() { return apiService.buildDolibarrHeaders(preferenceService.getToken()); }
        };
        getFileRequete().add(requete);
    }

    private void envoyerRequeteCommande(Commande commande, Response.Listener<String> successListener, Response.ErrorListener errorListener) {
        String url = buildUrl(preferenceService.getUrlCourante(), "orders");
        JSONObject body = preparerJsonCommande(commande);

        StringRequest requete = new StringRequest(Request.Method.POST, url,
                successListener,
                errorListener) {
            @Override
            public byte[] getBody() { return body.toString().getBytes(); }
            @Override
            public String getBodyContentType() { return "application/json; charset=utf-8"; }
            @Override
            public Map<String, String> getHeaders() { return apiService.buildDolibarrHeaders(preferenceService.getToken()); }
        };
        getFileRequete().add(requete);
    }

    /**
     * Envoie la commande dans le module DolOrders.
     * @param misAJour True si la commande a été créée avec succès dans le module natif.
     * @param idCommandeNatif L'ID retourné par Dolibarr si succès, sinon null.
     */
    private void envoyerDansDolOrders(Commande commande, boolean misAJour, String idCommandeNatif, Response.Listener<String> success, Response.ErrorListener error) {
        String url = buildUrl(preferenceService.getUrlCourante(), "dolorders/orders");
        
        JSONObject body = new JSONObject();
        try {
            body.put("socid", commande.getIdClient());
            body.put("nom_client", commande.getNomClient());
            body.put("ref_commande", idCommandeNatif != null ? idCommandeNatif : "");
            body.put("date_commande", DateUtilitaire.convertirDatePourIso8601(commande.getDateCommande()));
            body.put("montant_ttc", commande.getTotalTTC());
            body.put("mis_a_jour_effectue", misAJour ? "1" : "0");
            
            JSONArray lines = new JSONArray();
            for (LigneCommande ligne : commande.getLignes()) {
                JSONObject l = new JSONObject();
                l.put("fk_product", ligne.getArticle().getId());
                l.put("label", ligne.getArticle().getLabel());
                l.put("qty", ligne.getQuantite());
                l.put("price", ligne.getPrixUnitaire());
                l.put("remise", ligne.getPourcentageRemise());
                lines.put(l);
            }
            body.put("lines", lines);
        } catch (JSONException e) {
            Log.e("SYNC_DOLORDERS", "JSON Error", e);
        }

        StringRequest requete = new StringRequest(Request.Method.POST, url, success, error) {
            @Override
            public byte[] getBody() { return body.toString().getBytes(); }
            @Override
            public String getBodyContentType() { return "application/json; charset=utf-8"; }
            @Override
            public Map<String, String> getHeaders() { return apiService.buildDolibarrHeaders(preferenceService.getToken()); }
        };
        getFileRequete().add(requete);
    }

    private JSONObject preparerJsonCommande(Commande c) {
        JSONObject json = new JSONObject();
        try {
            json.put("socid", c.getIdClient());
            json.put("date", DateUtilitaire.convertirDatePourIso8601(c.getDateCommande()));
            json.put("type", "0");
            
            JSONArray lines = new JSONArray();
            for (LigneCommande ligne : c.getLignes()) {
                JSONObject l = new JSONObject();
                l.put("fk_product", ligne.getArticle().getId());
                l.put("qty", ligne.getQuantite());
                l.put("subprice", ligne.getPrixUnitaire());
                l.put("remise_percent", ligne.getPourcentageRemise());
                lines.put(l);
            }
            json.put("lines", lines);
            
        } catch (JSONException ignored) {}
        return json;
    }

    private String buildUrl(String baseUrl, String path) {
        String cleanBase = apiService.nettoyerBaseUrl(baseUrl);
        return Uri.parse(cleanBase).buildUpon().appendEncodedPath(path).build().toString();
    }

    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }
        return fileRequete;
    }
}