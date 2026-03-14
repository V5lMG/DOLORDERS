/*
 * Pas de copyright ni de droit d'auteur
 * ClientTeleversementService.java
 */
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

/**
 * Service gerant l'envoi des clients locaux vers le serveur Dolibarr.
 * Effectue d'abord la creation du tiers, puis l'insertion via DolOrders.
 *
 * @author Valentin Munier-Génie
 */
public class ClientTeleversementService {

    /** Contexte de l'application. */
    private final Context appContext;

    /** Service utilitaire pour les appels API. */
    private final ApiService apiService;

    /** Service d'acces aux preferences (URL, Token). */
    private final PreferenceService preferenceService;

    /** Service metier pour la gestion des clients. */
    private final ClientService clientService;

    /** Service de stockage local des clients. */
    private final ClientStockage clientStockage;

    /** File d'attente Volley pour les requetes reseau. */
    private RequestQueue fileRequete;

    /**
     * Initialise les services necessaires au televersement.
     *
     * @param context Contexte Android de l'application
     */
    public ClientTeleversementService(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = new ApiService(context);
        this.preferenceService = new PreferenceService(context);
        this.clientService = new ClientService(context);
        this.clientStockage = new ClientStockage(
                context,
                "clients_local.json",
                "clients_importe.json"
        );
    }

    /**
     * Interface de rappel pour le suivi de la synchronisation.
     */
    public interface OnSyncListener {
        /** Notifie la progression de l'envoi. */
        void onProgress(int actuel, int total);
        /** Notifie la fin du traitement avec les eventuelles erreurs. */
        void onTermine(List<String> erreurs);
    }

    /**
     * Lance le processus d'envoi d'une liste de clients.
     *
     * @param clients Liste des clients a televerser
     * @param listener Ecouteur pour la progression
     */
    public void lancerSynchronisation(
            List<Client> clients, OnSyncListener listener) {

        getFileRequete().getCache().clear();

        if (clients == null || clients.isEmpty()) {
            listener.onTermine(new ArrayList<>());
        } else {
            traiterProchainClient(clients, 0, listener, new ArrayList<>());
        }
    }

    /**
     * Traite un client de maniere recursive pour eviter la surcharge reseau.
     *
     * @param liste Liste complete
     * @param index Index courant
     * @param listener Ecouteur
     * @param erreurs Accumulateur d'erreurs
     */
    private void traiterProchainClient(
            List<Client> liste,
            int index,
            OnSyncListener listener,
            List<String> erreurs) {

        if (index >= liste.size()) {
            listener.onTermine(erreurs);
        } else {
            Client client = liste.get(index);

            envoyerRequeteThirdparty(
                    client,
                    idDolibarr -> executerEtape2(
                            client, idDolibarr, liste,
                            index, listener, erreurs
                    ),
                    error -> {
                        String msg = "Erreur création tiers";
                        String detail = apiService.messageLisibleVolley(
                                msg, error
                        );
                        erreurs.add("Impossible de créer le client "
                                + client.getNom() + ". Détail : " + detail);

                        listener.onProgress(index + 1, liste.size());
                        traiterProchainClient(
                                liste, index + 1, listener, erreurs
                        );
                    }
            );
        }
    }

    /**
     * Execute l'etape 2 (DolOrders) et gere la suppression locale si succes.
     *
     * @param client     Le client traite
     * @param idDolibarr L'ID genere par Dolibarr a l'etape 1
     * @param liste      Liste globale
     * @param index      Index courant
     * @param listener   Ecouteur
     * @param erreurs    Accumulateur d'erreurs
     */
    private void executerEtape2(
            Client client,
            int idDolibarr,
            List<Client> liste,
            int index,
            OnSyncListener listener,
            List<String> erreurs) {

        envoyerRequeteDolOrders(client, idDolibarr,
                success -> {
                    String idLocalASupprimer = client.getId();
                    client.setId(String.valueOf(idDolibarr));
                    basculerVersClientImporte(client);
                    clientService.supprimerClientParId(idLocalASupprimer);
                    listener.onProgress(index + 1, liste.size());
                    traiterProchainClient(liste, index + 1, listener, erreurs);
                },
                error -> {
                    String msg = "Le module DolOrders";
                    String detail = apiService.messageLisibleVolley(msg, error);
                    erreurs.add("Erreur sur " + client.getNom()
                            + " : " + detail);

                    listener.onProgress(index + 1, liste.size());
                    traiterProchainClient(liste, index + 1, listener, erreurs);
                }
        );
    }

    /**
     * Ajoute le client au cache importe pour la creation de commandes.
     *
     * @param client Le client a basculer
     */
    private void basculerVersClientImporte(Client client) {
        try {
            List<Client> importes = clientStockage.recupererListeImportee();
            boolean existe = false;
            int i = 0;

            while (i < importes.size() && !existe) {
                if (importes.get(i).getId().equals(client.getId())) {
                    existe = true;
                }
                i++;
            }

            if (!existe) {
                importes.add(client);
                clientStockage.sauvegarderClientsImportes(importes);
            }
        } catch (IOException | JSONException e) {
            Log.e("SYNC", "Impossible de basculer vers cache importé", e);
        }
    }

    /**
     * Envoie la requete pour creer un tiers dans le module natif Dolibarr.
     *
     * @param client Le client a creer
     * @param successListener Retour de l'ID en cas de succes
     * @param errorListener Retour d'erreur
     */
    private void envoyerRequeteThirdparty(
            Client client,
            Response.Listener<Integer> successListener,
            Response.ErrorListener errorListener) {

        String baseUrl = preferenceService.getUrlCourante();
        String url = buildUrl(baseUrl, "thirdparties");
        JSONObject body = preparerJsonThirdparty(client);

        StringRequest requete = new StringRequest(
                Request.Method.POST,
                url,
                response -> {
                    try {
                        String strClean = response.trim().replace("\"", "");
                        int id = Integer.parseInt(strClean);
                        successListener.onResponse(id);
                    } catch (Exception e) {
                        VolleyError err = new VolleyError("ID tiers invalide");
                        errorListener.onErrorResponse(err);
                    }
                },
                errorListener) {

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
                String token = preferenceService.getToken();
                return apiService.buildDolibarrHeaders(token);
            }
        };

        requete.setShouldCache(false);
        getFileRequete().add(requete);
    }

    /**
     * Envoie la requete finale au module DolOrders.
     *
     * @param client          Le client concerne
     * @param idDolibarr      Son ID distant
     * @param successListener Retour de succes
     * @param errorListener   Retour d'erreur
     */
    private void envoyerRequeteDolOrders(
            Client client,
            int idDolibarr,
            Response.Listener<JSONObject> successListener,
            Response.ErrorListener errorListener) {

        String baseUrl = preferenceService.getUrlCourante();
        String url = buildUrl(baseUrl, "dolcustomersapi/dol_clients");
        JSONObject jsonBody = preparerJsonDolOrders(
                client, idDolibarr
        );
        final String requestBody = jsonBody.toString();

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
            public byte[] getBody() {
                return requestBody.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                );
            }

            @Override
            public String getBodyContentType() {
                return "application/json; charset=utf-8";
            }

            @Override
            public Map<String, String> getHeaders() {
                String token = preferenceService.getToken();
                Map<String, String> headers = apiService
                        .buildDolibarrHeaders(token);
                headers.put("Accept", "application/json");
                return headers;
            }
        };

        requete.setShouldCache(false);
        getFileRequete().add(requete);
    }

    /**
     * Construit une URL propre.
     *
     * @param baseUrl Base de l'URL
     * @param path Chemin a ajouter
     * @return URL complete
     */
    private String buildUrl(String baseUrl, String path) {
        String cleanBase = apiService.nettoyerBaseUrl(baseUrl);
        return Uri.parse(cleanBase).buildUpon()
                .appendEncodedPath(path).build().toString();
    }

    /**
     * Prepare le JSON pour l'API Thirdparty native.
     *
     * @param c Le client
     * @return Le payload JSON
     */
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
        } catch (JSONException ignored) {
            // Pas de gestion specifique demandee
        }
        return json;
    }

    /**
     * Prepare le JSON pour le module DolOrders.
     *
     * @param c          Le client
     * @param idDolibarr L'ID retourne par la premiere etape
     * @return Le payload JSON
     */
    private JSONObject preparerJsonDolOrders(
            Client c, int idDolibarr) {

        JSONObject json = new JSONObject();
        try {
            json.put("id_client", idDolibarr);
            json.put("maj_effectue", 1);

            Object nomClient = (idDolibarr >= 0) ? idDolibarr : c.getNom();
            json.put("nom_client", nomClient);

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
        } catch (JSONException ignored) {
            // Pas de gestion specifique demandee
        }
        return json;
    }

    /**
     * Utilise l'instance unique de la file Volley pour eviter la saturation RAM.
     *
     * @return La file de requetes unique
     */
    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }
        return fileRequete;
    }
}