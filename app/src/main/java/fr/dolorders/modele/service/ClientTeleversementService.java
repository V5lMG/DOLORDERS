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
import java.nio.charset.StandardCharsets;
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

    private static final String TAG = "ClientTeleversement";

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
                    idDolibarr -> {
                        // ÉTAPE 1 SUCCÈS : On passe à l'étape 2 sans erreur native
                        executerEtape2(client, idDolibarr, true, null, liste, index, listener, erreurs);
                    },
                    error -> {
                        // ÉTAPE 1 ÉCHEC : On récupère juste le détail, on n'ajoute pas encore à la liste d'erreurs
                        String msg = "Erreur sur le module client de l'ERP";
                        String detailErrNative = apiService.messageLisibleVolley(msg, error);
                        Log.e(TAG, "Échec Natif pour " + client.getNom() + " : " + detailErrNative);

                        // On lance l'étape 2 quand même (id 0, etape1Ok = false)
                        executerEtape2(client, 0, false, detailErrNative, liste, index, listener, erreurs);
                    }
            );
        }
    }

    /**
     * Execute l'etape 2 (DolCustomers) et finalise le traitement local du client.
     *
     * @param client          Le client traite
     * @param idDolibarr      L'ID genere par Dolibarr a l'etape 1 (0 si echec)
     * @param etape1Ok        True si l'API de l'ERP a reussi, False sinon
     * @param detailErrNative Le détail de l'erreur si l'étape 1 a échoué (null sinon)
     * @param liste           Liste globale
     * @param index           Index courant
     * @param listener        Ecouteur
     * @param erreurs         Accumulateur d'erreurs
     */
    private void executerEtape2(
            Client client,
            int idDolibarr,
            boolean etape1Ok,
            String detailErrNative,
            List<Client> liste,
            int index,
            OnSyncListener listener,
            List<String> erreurs) {

        envoyerRequeteDolOrders(client, idDolibarr, etape1Ok,
                success -> {
                    // ÉTAPE 2 SUCCÈS
                    finaliserClientLocalement(client, idDolibarr, etape1Ok, true, detailErrNative, null, liste, index, listener, erreurs);
                },
                error -> {
                    // ÉTAPE 2 ÉCHEC : On récupère le détail
                    String msg = "Erreur sur le module DolCustomers";
                    String detailErrCustom = apiService.messageLisibleVolley(msg, error);
                    Log.e(TAG, "Échec Custom pour " + client.getNom() + " : " + detailErrCustom);

                    finaliserClientLocalement(client, idDolibarr, etape1Ok, false, detailErrNative, detailErrCustom, liste, index, listener, erreurs);
                }
        );
    }

    /**
     * Gère la création du message d'erreur approprié et la suppression locale en fonction des résultats.
     */
    private void finaliserClientLocalement(Client client, int idDolibarr, boolean etape1Ok, boolean etape2Ok,
                                           String errNative, String errCustom,
                                           List<Client> liste, int index, OnSyncListener listener, List<String> erreurs) {

        if (!etape1Ok && !etape2Ok) {
            // ÉCHEC TOTAL : On affiche un seul message global
            String echecTotalMsg = "Impossible d'importer le client " + client.getNom() + " (Droits insuffisants sur le module de l'ERP ET sur DolCustomers). Le client est conservé localement.";
            Log.e(TAG, echecTotalMsg);
            erreurs.add(echecTotalMsg);
            // => ON NE SUPPRIME PAS LE CLIENT EN LOCAL

        } else {
            // SUCCÈS PARTIEL OU TOTAL : Le client a été inséré quelque part
            String idLocalASupprimer = client.getId();

            // Gestion des avertissements pour les succès partiels
            if (etape1Ok && !etape2Ok) {
                erreurs.add("Avertissement : Le client " + client.getNom() + " a été inséré dans l'ERP mais l'import dans DolCustomers a échoué.");
            } else if (!etape1Ok && etape2Ok) {
                erreurs.add("Avertissement : Le client " + client.getNom() + " a été importé dans DolCustomers mais a échoué dans le module de l'ERP.");
            }

            // Si l'étape 1 a réussi, on lie l'ID ERP Dolibarr pour d'éventuelles futures commandes
            if (etape1Ok) {
                client.setId(String.valueOf(idDolibarr));
                basculerVersClientImporte(client);
            }

            // Puisqu'il y a eu au moins une réussite, on supprime de la liste locale (téléphone)
            clientService.supprimerClientParId(idLocalASupprimer);
            Log.d(TAG, "Client " + client.getNom() + " traité (Client ERP: " + etape1Ok + " | DolCustomers: " + etape2Ok + "). Supprimé localement.");
        }

        // On passe au client suivant
        listener.onProgress(index + 1, liste.size());
        traiterProchainClient(liste, index + 1, listener, erreurs);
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
            Log.e(TAG, "Impossible de basculer vers cache importé", e);
        }
    }

    /**
     * Envoie la requete pour creer un tiers dans le module client de l'ERP (thirdparties).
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
                return body.toString().getBytes(StandardCharsets.UTF_8);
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
     * Envoie la requete finale au module DolCustomers.
     *
     * @param client          Le client concerne
     * @param idDolibarr      Son ID distant (0 si echec etape 1)
     * @param etape1Ok        Si la creation dans l'ERP a reussi
     * @param successListener Retour de succes
     * @param errorListener   Retour d'erreur
     */
    private void envoyerRequeteDolOrders(
            Client client,
            int idDolibarr,
            boolean etape1Ok,
            Response.Listener<JSONObject> successListener,
            Response.ErrorListener errorListener) {

        String baseUrl = preferenceService.getUrlCourante();
        String url = buildUrl(baseUrl, "dolcustomersapi/dol_clients");
        JSONObject jsonBody = preparerJsonDolOrders(client, idDolibarr, etape1Ok);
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
                error -> {
                    // Log détaillé en cas d'erreur 500 sur le module DolCustomers
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        try {
                            String errorBody = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                            Log.e(TAG, "--- ERREUR DOLCUSTOMERS ---");
                            Log.e(TAG, "Status: " + error.networkResponse.statusCode);
                            Log.e(TAG, "Body: " + errorBody);
                        } catch (Exception ignored) {}
                    }
                    errorListener.onErrorResponse(error);
                }) {

            @Override
            public byte[] getBody() {
                return requestBody.getBytes(StandardCharsets.UTF_8);
            }

            @Override
            public String getBodyContentType() {
                return "application/json; charset=utf-8";
            }

            @Override
            public Map<String, String> getHeaders() {
                String token = preferenceService.getToken();
                Map<String, String> headers = apiService.buildDolibarrHeaders(token);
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
     * Prepare le JSON pour l'API du module client de l'ERP.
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
     * Prepare le JSON pour le module DolCustomers.
     *
     * @param c          Le client
     * @param idDolibarr L'ID retourne par la premiere etape
     * @param etape1Ok   True si l'etape 1 a reussi
     * @return Le payload JSON
     */
    private JSONObject preparerJsonDolOrders(Client c, int idDolibarr, boolean etape1Ok) {
        JSONObject json = new JSONObject();
        try {
            // Si l'étape 1 échoue, on n'a pas d'ID, on envoie une chaîne vide
            json.put("id_client", etape1Ok ? String.valueOf(idDolibarr) : "");

            // maj_effectue passe à 0 si la création dans l'ERP a échouée
            json.put("maj_effectue", etape1Ok ? 1 : 0);
            json.put("nom_client", c.getNom());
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