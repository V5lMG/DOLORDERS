/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * ApiService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.android.volley.VolleyError;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import fr.dolorders.R;

/**
 * Fournit des utilitaires communs aux services appelant l'API.
 * Centralise la preparation des en-tetes et des messages d'erreur.
 *
 * @author Valentin Munier-Génie
 * @author Erwan Thierry
 */
public class ApiService {

    /** Contexte applicatif. */
    protected final Context appContext;

    /**
     * Initialise le service API.
     *
     * @param context Contexte Android
     */
    public ApiService(Context context) {
        this.appContext = context;
    }

    /**
     * Nettoie l'URL de base en supprimant le "/" final si present.
     *
     * @param baseUrl URL brute
     * @return URL nettoyee ou chaine vide
     */
    protected String nettoyerBaseUrl(String baseUrl) {
        String urlNettoyee = "";

        if (baseUrl != null) {
            if (baseUrl.endsWith("/")) {
                urlNettoyee = baseUrl.substring(0, baseUrl.length() - 1);
            } else {
                urlNettoyee = baseUrl;
            }
        }

        return urlNettoyee;
    }

    /**
     * Construit les en-tetes Dolibarr (DOLAPIKEY et type JSON).
     *
     * @param token Token d'API
     * @return Map d'en-tetes HTTP
     */
    public Map<String, String> buildDolibarrHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Accept", "application/json");
        headers.put("DOLAPIKEY", token);
        return headers;
    }

    /**
     * Retourne un message lisible a partir d'une erreur Volley.
     *
     * @param prefix Message par defaut
     * @param error Erreur Volley
     * @return Message utilisateur traduit et formaté
     */
    public String messageLisibleVolley(String prefix, VolleyError error) {
        String resultat = prefix;

        if (error != null) {
            if (error.networkResponse == null) {
                resultat = messageErreurReseau();
            } else {
                int code = error.networkResponse.statusCode;

                if (code == 401) {
                    resultat = "401 Unauthorized : Votre clé API est "
                            + "introuvable ou incorrecte. Assurez-vous d'avoir "
                            + "bien passé la clé dans l'en-tête (header) "
                            + "HTTP DOLAPIKEY.";
                } else if (code == 403) {
                    resultat = "403 Forbidden : Votre clé API est correcte, "
                            + "mais l'utilisateur lié à cette clé n'a pas les "
                            + "droits suffisants dans Dolibarr pour créer un "
                            + "tiers. Vous devez vérifier les permissions du "
                            + "module \"Tiers\" pour cet utilisateur précis.";
                } else if (code == 500) {
                    resultat = "Code 500 Internal Server Error.";
                } else {
                    String msgExtrait = extraireMessageJson(error);
                    if (msgExtrait != null && !msgExtrait.isEmpty()) {
                        resultat = msgExtrait;
                    } else {
                        resultat = messageSelonCodeHttp(prefix, code);
                    }
                }
            }
        }

        return resultat;
    }

    /**
     * Tente d'extraire le message d'erreur envoye par le serveur Dolibarr.
     *
     * @param error Erreur Volley contenant la reponse reseau
     * @return Le message extrait ou null si le decodage echoue
     */
    private String extraireMessageJson(VolleyError error) {
        String messageExtrait = null;

        try {
            String body = new String(error.networkResponse.data, StandardCharsets.UTF_8);
            JSONObject json = new JSONObject(body);

            if (json.has("error")) {
                JSONObject errorObj = json.getJSONObject("error");
                String msg = errorObj.optString("message", "");
                int internalCode = errorObj.optInt("code", 0);

                if (!msg.isEmpty()) {
                    messageExtrait = msg + (internalCode != 0
                            ? " (Code " + internalCode + ")" : "");
                }
            } else if (json.has("message")) {
                messageExtrait = json.getString("message");
            }
        } catch (Exception e) {
            Log.e("API_SERVICE", "Erreur decodage message serveur");
        }

        return messageExtrait;
    }

    /**
     * Genere un message utilisateur generique selon un code HTTP.
     *
     * @param prefix Message par defaut
     * @param code Code HTTP de la reponse
     * @return Message adapte a l'erreur
     */
    private String messageSelonCodeHttp(String prefix, int code) {
        String resultat;

        if (code == 404) {
            resultat = "La ressource demandée n'existe plus sur le "
                    + "serveur (404).";
        } else if (code >= 500) {
            resultat = "Erreur technique du serveur Dolibarr (Code "
                    + code + ").";
        } else {
            resultat = prefix + " (Erreur HTTP " + code + ")";
        }

        return resultat;
    }

    /**
     * Fournit le message associe a une erreur reseau (hors requete HTTP).
     *
     * @return Message resolu via les ressources ou par defaut
     */
    private String messageErreurReseau() {
        String resultat = "Impossible de joindre le serveur. "
                + "Vérifiez votre connexion.";

        if (appContext != null) {
            resultat = appContext.getString(R.string.tel_msg_erreur_connexion);
        }

        return resultat;
    }

    /**
     * Affiche un message via Toast a partir d'une ressource string.
     *
     * @param messageRes Identifiant de la chaine de caracteres
     */
    public void afficherToast(int messageRes) {
        if (appContext != null && messageRes != 0) {
            Toast.makeText(
                    appContext,
                    appContext.getString(messageRes),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}