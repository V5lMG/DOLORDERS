package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest; // Import important
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.utilitaire.DateUtilitaire;

public class SyncService {

    private final Context appContext;
    private final ApiService apiService;
    private final FichierService fichierService;
    private final ClientService clientService;
    private RequestQueue fileRequete;

    public SyncService(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = new ApiService(context);
        this.fichierService = new FichierService(context);
        this.clientService = new ClientService(context);
    }

    public interface OnSyncListener {
        void onProgress(int actuel, int total);
        void onTermine();
        void onErreur(String message);
    }

    public void lancerSynchronisation(List<Client> clients, OnSyncListener listener) {
        if (clients == null || clients.isEmpty()) {
            listener.onTermine();
            return;
        }
        traiterProchainClient(clients, 0, listener);
    }

    private void traiterProchainClient(List<Client> liste, int index, OnSyncListener listener) {
        if (index >= liste.size()) {
            listener.onTermine();
            return;
        }

        Client client = liste.get(index);

        envoyerRequeteThirdparty(client,
                idDolibarr -> {
                    envoyerRequeteDolOrders(client, idDolibarr,
                            success -> {
                                clientService.supprimerClient(client);
                                listener.onProgress(index + 1, liste.size());
                                traiterProchainClient(liste, index + 1, listener);
                            },
                            error -> listener.onErreur(apiService.messageLisibleVolley("Erreur Module", error))
                    );
                },
                error -> listener.onErreur(apiService.messageLisibleVolley("Erreur Tiers", error))
        );
    }

    /**
     * Étape 1 : Création du tiers (Utilisation de StringRequest pour l'ID brut).
     */
    private void envoyerRequeteThirdparty(Client client,
                                          Response.Listener<Integer> successListener,
                                          Response.ErrorListener errorListener) {

        String url = buildUrl(fichierService.getUrlCourante(), "thirdparties");
        JSONObject body = preparerJsonThirdparty(client);

        // StringRequest car Dolibarr répond "4086" et non {"id": 4086}
        StringRequest requete = new StringRequest(
                Request.Method.POST,
                url,
                response -> {
                    Log.e("SYNC_RESPONSE_BRUTE", "Réponse reçue : " + response);
                    try {
                        // Nettoyage de la chaîne (suppression des guillemets éventuels)
                        int id = Integer.parseInt(response.trim().replace("\"", ""));
                        successListener.onResponse(id);
                    } catch (Exception e) {
                        Log.e("SYNC_DEBUG", "Erreur format ID : " + response);
                        errorListener.onErrorResponse(new com.android.volley.VolleyError("Format ID incorrect"));
                    }
                },
                error -> {
                    Log.e("SYNC_VOLLEY_ERROR", "Cause : " + error.toString());
                    errorListener.onErrorResponse(error);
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
                return apiService.buildDolibarrHeaders(fichierService.getToken());
            }
        };

        requete.setShouldCache(false);
        getFileRequete().add(requete);
    }

    /**
     * Étape 2 : Création dans l'extension DolOrders.
     */
    private void envoyerRequeteDolOrders(Client client,
                                         int idDolibarr,
                                         Response.Listener<JSONObject> successListener,
                                         Response.ErrorListener errorListener) {

        String url = buildUrl(fichierService.getUrlCourante(), "dolcustomersapi/dol_clients");

        // Log du JSON pour vérification avant envoi
        JSONObject body = preparerJsonDolOrders(client, idDolibarr);
        Log.d("SYNC_STEP2", "JSON envoyé à DolOrders : " + body.toString());

        JsonObjectRequest requete = new JsonObjectRequest(
                Request.Method.POST,
                url,
                body,
                response -> {
                    Log.d("SYNC_STEP2", "Succès final pour : " + client.getNom());
                    successListener.onResponse(response);
                },
                error -> {
                    Log.e("SYNC_STEP2_ERROR", "Code 400 - Détails : " + apiService.messageLisibleVolley("Erreur API", error));
                    errorListener.onErrorResponse(error);
                }) {

            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = apiService.buildDolibarrHeaders(fichierService.getToken());
                // Important : On précise au serveur que l'on envoie du JSON
                headers.put("Content-Type", "application/json; charset=utf-8");
                return headers;
            }
        };

        requete.setShouldCache(false);
        getFileRequete().add(requete);
    }

    private String buildUrl(String baseUrl, String path) {
        String cleanBase = apiService.nettoyerBaseUrl(baseUrl);
        return Uri.parse(cleanBase)
                .buildUpon()
                .appendEncodedPath(path)
                .build()
                .toString();
    }

    private JSONObject preparerJsonThirdparty(Client c) {
        JSONObject json = new JSONObject();
        try {
            json.put("name", c.getNom());
            json.put("name_alias", c.getFkUserSaisie());
            json.put("client", "1");
            json.put("code_client", "auto");
            json.put("address", c.getAdresse());
            json.put("zip", c.getCodePostal());
            json.put("town", c.getVille());
            json.put("phone", c.getTelephone());
            json.put("email", c.getMail());
            json.put("country_code", "FR");
        } catch (JSONException e) { Log.e("Sync", "JSON Error", e); }
        return json;
    }

    private JSONObject preparerJsonDolOrders(Client c, int idDolibarr) {
        JSONObject json = new JSONObject();
        try {
            // Types numériques obligatoires
            json.put("id_client", idDolibarr);
            json.put("maj_effectue", 0);
            json.put("status", 1); // Ajouté car présent dans le GET
            json.put("ref", "auto"); // Ajouté car présent dans le GET

            // Données textuelles
            json.put("nom_client", c.getNom());
            json.put("adresse", c.getAdresse());
            json.put("code_postal", c.getCodePostal());
            json.put("ville", c.getVille());
            json.put("tel", c.getTelephone());
            json.put("email", c.getMail());
            json.put("fk_user_saisie", "1"); // Le GET montre "1" (String ou Int)

            // CONVERSION DES DATES EN TIMESTAMPS (Secondes)
            // On suppose que DateUtilitaire peut convertir votre String en long
            String tsSaisie = c.getTmsSaisie();
            String tsRemontee = String.valueOf(System.currentTimeMillis() / 1000); // Maintenant en secondes

            json.put("tms_saisie", tsSaisie);
            json.put("tms_remontee", tsRemontee);

        } catch (JSONException e) {
            Log.e("Sync", "JSON Error", e);
        }
        return json;
    }

    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }
        return fileRequete;
    }
}