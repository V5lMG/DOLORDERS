/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * ApiService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.widget.Toast;

import com.android.volley.VolleyError;

import java.util.HashMap;
import java.util.Map;

/**
 * Fournit des utilitaires communs
 * aux services appelant l'API.
 *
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
    protected Map<String, String> buildDolibarrHeaders(String token) {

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

        return messageSelonCodeHttp(prefix,
                error.networkResponse.statusCode);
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

        if (code == 401 || code == 403) {
            return "Identifiant ou mot de passe incorrect.";
        }

        if (code >= 500) {
            return "Serveur indisponible. Réessayez plus tard.";
        }

        return prefix + " (HTTP " + code + ")";
    }

    /**
     * Fournit le message associé
     * à une erreur réseau.
     *
     * @return message réseau
     */
    private String messageErreurReseau() {

        return "Problème réseau. Vérifiez votre connexion "
                + "et l’URL de l’API.";
    }

    /**
     * Affiche un message via Toast
     * à partir d'une ressource.
     *
     * @param messageRes id de chaîne
     */
    protected void afficherToast(int messageRes) {

        if (appContext != null && messageRes != 0) {
            Toast.makeText(
                    appContext,
                    appContext.getString(messageRes),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
