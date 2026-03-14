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

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

public class ClientTeleversementService {

    private final Context appContext;
    private final ApiService apiService;
    private final PreferenceService preferenceService;
    private final ClientService clientService;
    private final ClientStockage clientStockage;
    private RequestQueue fileRequete;

    public ClientTeleversementService(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = new ApiService(context);
        this.preferenceService = new PreferenceService(context);
        this.clientService = new ClientService(context);
        this.clientStockage = new ClientStockage(context, "clients_local.json", "clients_importe.json");
    }

    public interface OnSyncListener {
        void onProgress(int actuel, int total);
        void onTermine(List<String> erreurs);
    }

    public void lancerSynchronisation(List<Client> clients, OnSyncListener listener) {
        if (clients == null || clients.isEmpty()) {
            listener.onTermine(new ArrayList<>());
            return;
        }
        traiterProchainClient(clients, 0, listener, new ArrayList<>());
    }

    private void traiterProchainClient(List<Client> liste, int index, OnSyncListener listener, List<String> erreurs) {
        if (index >= liste.size()) {
            listener.onTermine(erreurs);
            return;
        }

        Client client = liste.get(index);

        // Étape 1 : Création du tiers (Dolibarr Core)
        envoyerRequeteThirdparty(client,
                idDolibarr -> {
                    // Si l'étape 1 réussit, on lance l'étape 2 avec l'ID
                    executerEtape2(client, idDolibarr, true, liste, index, listener, erreurs);
                },
                error -> {
                    // Si l'étape 1 échoue, on stocke l'erreur et on continue avec le client suivant.
                    String detail = apiService.messageLisibleVolley("Erreur création tiers", error);
                    erreurs.add("Impossible de créer le client " + client.getNom() + ". Détail : " + detail);

                    // On notifie le progrès et on passe au suivant
                    listener.onProgress(index + 1, liste.size());
                    traiterProchainClient(liste, index + 1, listener, erreurs);
                }
        );
    }

    /**
     * Exécute l'étape 2 et gère la suppression locale uniquement en cas de succès total.
     */
    private void executerEtape2(Client client, int idDolibarr, boolean etape1Reussie, List<Client> liste, int index, OnSyncListener listener, List<String> erreurs) {
        envoyerRequeteDolOrders(client, idDolibarr, etape1Reussie,
                success -> {
                    // Succès total : l'étape 1 (Tiers) ET l'étape 2 ont réussi
                    if (etape1Reussie) {
                        // On garde l'identifiant local temporairement pour la suppression
                        String idLocalASupprimer = client.getId();
                        
                        // On met à jour l'objet client avec son nouvel ID Dolibarr avant de le basculer dans les imports
                        client.setId(String.valueOf(idDolibarr));
                        basculerVersClientImporte(client);
                        
                        // Suppression du fichier local en utilisant l'ID local d'origine
                        clientService.supprimerClientParId(idLocalASupprimer);
                    }

                    listener.onProgress(index + 1, liste.size());
                    traiterProchainClient(liste, index + 1, listener, erreurs);
                },
                error -> {
                    // En cas d'erreur à l'étape 2, on stocke l'erreur et on continue
                    String detail = apiService.messageLisibleVolley("Le module DolOrders", error);
                    erreurs.add("Erreur sur " + client.getNom() + " : " + detail);

                    // On notifie le progrès et on passe au suivant
                    listener.onProgress(index + 1, liste.size());
                    traiterProchainClient(liste, index + 1, listener, erreurs);
                }
        );
    }

    /**
     * Ajoute le client au fichier des clients importés (cache local) pour permettre
     * la création immédiate de commandes sans attendre un rechargement global.
     */
    private void basculerVersClientImporte(Client client) {
        try {
            // On récupère la liste actuelle des importés
            List<Client> importes = clientStockage.recupererListeImportee();
            
            // Vérification si déjà présent (sécurité)
            boolean existe = false;
            for (Client c : importes) {
                if (c.getId().equals(client.getId())) {
                    existe = true;
                    break;
                }
            }

            if (!existe) {
                importes.add(client);
                clientStockage.sauvegarderClientsImportes(importes);
            }
        } catch (IOException | JSONException e) {
            Log.e("SYNC_SERVICE", "Impossible de basculer le client vers le cache importé", e);
        }
    }

    private void envoyerRequeteThirdparty(Client client,
                                          Response.Listener<Integer> successListener,
                                          Response.ErrorListener errorListener) {

        String url = buildUrl(preferenceService.getUrlCourante(), "thirdparties");
        JSONObject body = preparerJsonThirdparty(client);

        StringRequest requete = new StringRequest(
                Request.Method.POST,
                url,
                response -> {
                    try {
                        int id = Integer.parseInt(response.trim().replace("\"", ""));
                        successListener.onResponse(id);
                    } catch (Exception e) {
                        errorListener.onErrorResponse(new VolleyError("Réponse serveur invalide (ID tiers)"));
                    }
                },
                errorListener) {
            @Override
            public byte[] getBody() { return body.toString().getBytes(); }
            @Override
            public String getBodyContentType() { return "application/json; charset=utf-8"; }
            @Override
            public Map<String, String> getHeaders() { return apiService.buildDolibarrHeaders(preferenceService.getToken()); }
        };
        requete.setShouldCache(false);
        getFileRequete().add(requete);
    }

    private void envoyerRequeteDolOrders(Client client, int idDolibarr, boolean etape1Reussie,
                                         Response.Listener<JSONObject> successListener,
                                         Response.ErrorListener errorListener) {

        String url = buildUrl(preferenceService.getUrlCourante(), "dolcustomersapi/dol_clients");
        final String requestBody = preparerJsonDolOrders(client, idDolibarr, etape1Reussie).toString();

        StringRequest requete = new StringRequest(
                Request.Method.POST,
                url,
                response -> {
                    try {
                        successListener.onResponse(new JSONObject(response));
                    } catch (JSONException e) {
                        successListener.onResponse(new JSONObject());
                    }
                },
                errorListener) {
            @Override
            public byte[] getBody() { return requestBody.getBytes(java.nio.charset.StandardCharsets.UTF_8); }
            @Override
            public String getBodyContentType() { return "application/json; charset=utf-8"; }
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = apiService.buildDolibarrHeaders(preferenceService.getToken());
                headers.put("Accept", "application/json");
                return headers;
            }
        };
        requete.setShouldCache(false);
        getFileRequete().add(requete);
    }

    private String buildUrl(String baseUrl, String path) {
        String cleanBase = apiService.nettoyerBaseUrl(baseUrl);
        return Uri.parse(cleanBase).buildUpon().appendEncodedPath(path).build().toString();
    }

    private JSONObject preparerJsonThirdparty(Client c) {
        JSONObject json = new JSONObject();
        try {
            json.put("name", c.getNom());
            json.put("commercial_id", c.getFkUserSaisie());
            json.put("client", "1");
            json.put("code_client", "auto");
            json.put("address", c.getAdresse());
            json.put("zip", c.getCodePostal());
            json.put("town", c.getVille());
            json.put("phone", c.getTelephone());
            json.put("email", c.getMail());
            json.put("country_code", "FR");
        } catch (JSONException ignored) {}
        return json;
    }

    private JSONObject preparerJsonDolOrders(Client c, int idDolibarr, boolean etape1Reussie) {
        JSONObject json = new JSONObject();
        try {
            json.put("id_client", idDolibarr);
            json.put("maj_effectue", etape1Reussie ? 1 : 0);
            json.put("nom_client", (idDolibarr >= 0) ? idDolibarr : c.getNom());
            json.put("adresse", c.getAdresse());
            json.put("code_postal", c.getCodePostal());
            json.put("ville", c.getVille());
            json.put("tel", c.getTelephone());
            json.put("email", c.getMail());
            json.put("tms_saisie", c.getTmsSaisie());
            json.put("tms_remontee", DateUtilitaire.getMaintenantDate());
            json.put("fk_user_saisie", c.getCommercialName());
            json.put("ref", "auto");
            json.put("status", 1);
        } catch (JSONException ignored) {}
        return json;
    }

    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }
        return fileRequete;
    }
}