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

import java.util.HashMap;
import java.util.Map;

import fr.dolorders.R;

/**
 * Fournit des utilitaires communs
 * aux services appelant l'API.
 * Centralise la préparation des
 * en-têtes et des messages d'erreur.
 *
 * @author Valentin Munier-Génie
 * @author Erwan Thierry
 */
public class ApiService {

    /**
     * Contexte applicatif.
     */
    protected final Context appContext;

    /**
     * Initialise le service API.
     *
     * @param context contexte Android
     */
    public ApiService(Context context) {
        this.appContext = context;
    }

    /**
     * Nettoie l'URL de base.
     * Supprime le "/" final si présent.
     *
     * @param baseUrl URL brute
     * @return URL nettoyée ou chaîne vide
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
     * Construit les en-têtes Dolibarr.
     * Ajoute DOLAPIKEY et le type JSON.
     *
     * @param token token d'API
     * @return map d'en-têtes HTTP
     */
    public Map<String, String> buildDolibarrHeaders(String token) {

        Map<String, String> headers = new HashMap<>();

        headers.put("Accept", "application/json");
        headers.put("DOLAPIKEY", token);

        return headers;
    }

    /**
     * Retourne un message lisible
     * à partir d'une erreur Volley.
     *
     * Centralise la logique de
     * traitement des erreurs HTTP
     * et réseau.
     *
     * @param prefix message par défaut
     * @param error erreur Volley
     * @return message utilisateur
     */
    public String messageLisibleVolley(String prefix, VolleyError error) {

        if (error == null) {
            return prefix;
        }

        if (error.networkResponse == null) {
            return messageErreurReseau();
        }

        int statusCode = error.networkResponse.statusCode;

        // Gestion spécifique des erreurs demandées (Authentification, Permissions, Serveur)
        if (statusCode == 401) {
            return "401 Unauthorized : Votre clé API est introuvable ou incorrecte. Assurez-vous d'avoir bien passé la clé dans l'en-tête (header) HTTP DOLAPIKEY.";
        }
        if (statusCode == 403) {
            return "403 Forbidden : Votre clé API est correcte, mais l'utilisateur lié à cette clé n'a pas les droits suffisants dans Dolibarr pour créer un tiers. Vous devez vérifier les permissions du module \"Tiers\" pour cet utilisateur précis.";
        }
        if (statusCode == 500) {
            return "500 Internal Server Error : Ce code indique que la requête a atteint le serveur, mais qu'un problème inattendu s'est produit lors de l'exécution du code PHP ou de l'insertion en base de données.";
        }

        // Tentative d'extraction du message d'erreur envoyé par le serveur (JSON Dolibarr)
        try {
            String responseBody = new String(error.networkResponse.data, "UTF-8");
            JSONObject json = new JSONObject(responseBody);
            
            // Dolibarr v19+ structure : {"error": {"code": 404, "message": "..."}}
            if (json.has("error")) {
                JSONObject errorObj = json.getJSONObject("error");
                String msg = errorObj.optString("message", "");
                int internalCode = errorObj.optInt("code", 0);
                
                if (!msg.isEmpty()) {
                    return msg + (internalCode != 0 ? " (Code " + internalCode + ")" : "");
                }
            } else if (json.has("message")) {
                return json.getString("message");
            }
        } catch (Exception e) {
            Log.e("API_SERVICE", "Erreur lors du décodage du message serveur");
        }

        return messageSelonCodeHttp(prefix, statusCode);
    }

    /**
     * Génère un message utilisateur
     * selon un code HTTP.
     *
     * @param prefix message par défaut
     * @param code code HTTP
     * @return message adapté
     */
    private String messageSelonCodeHttp(
            String prefix, int code) {

        if (code == 404) {
            return "La ressource demandée n'existe plus sur le serveur (404).";
        }

        if (code >= 500) {
            return "Erreur technique du serveur Dolibarr (Code " + code + ").";
        }

        return prefix + " (Erreur HTTP " + code + ")";
    }

    /**
     * Fournit le message associé
     * à une erreur réseau.
     *
     * @return message réseau
     */
    private String messageErreurReseau() {
        if (appContext != null) {
            return appContext.getString(R.string.tel_msg_erreur_connexion);
        }
        return "Impossible de joindre le serveur. Vérifiez votre connexion.";
    }

    /**
     * Affiche un message via Toast
     * à partir d'une ressource.
     *
     * @param messageRes id de chaîne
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
