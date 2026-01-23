/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * AuthentificationService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.modele.stockage.StockageSession;

public final class AuthentificationService {

    private final Context appContext;
    private final StockageSession stockageSession;

    private RequestQueue fileRequete; // singleton "app" via getter

    public AuthentificationService(Context context, StockageSession stockageSession) {
        this.appContext = context.getApplicationContext();
        this.stockageSession = stockageSession;
    }

    /**
     * Style "cours" : on envoie la requête, et on délègue le traitement dans des méthodes dédiées.
     * - successListener : reçoit l'utilisateur connecté
     * - errorListener : reçoit l'erreur volley (réseau/HTTP)
     */
    public void seConnecter(String baseUrl, String login, String motDePasse,
                            Response.Listener<Utilisateur> successListener,
                            Response.ErrorListener errorListener) {

        String cleanBase = nettoyerBaseUrl(baseUrl);
        String urlLogin = buildLoginUrl(cleanBase, login, motDePasse);

        JsonObjectRequest requeteLogin = new JsonObjectRequest(
                Request.Method.GET,
                urlLogin,
                null,
                reponseJson -> traiterReponseLogin(reponseJson, cleanBase, login, successListener, errorListener),
                errorListener
        );

        requeteLogin.setShouldCache(false);
        getFileRequete().add(requeteLogin);
    }

    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }
        return fileRequete;
    }

    private String buildLoginUrl(String cleanBaseUrl, String login, String motDePasse) {
        return Uri.parse(cleanBaseUrl)
                .buildUpon()
                .appendPath("login")
                .appendQueryParameter("login", login)
                .appendQueryParameter("password", motDePasse)
                .build()
                .toString();
    }

    private void traiterReponseLogin(JSONObject reponseJson, String cleanBase,
                                     String login, Response.Listener<Utilisateur> successListener,
                                     Response.ErrorListener errorListener) {
        try {
            String token = extraireToken(reponseJson);
            if (token == null || token.isEmpty()) {
                afficherToast("Impossible de récupérer le token (réponse serveur inattendue).");
                return;
            }

            sauvegarderSession(cleanBase, token);

            envoyerRequeteUtilisateur(cleanBase, token, login, successListener, errorListener);

        } catch (JSONException e) {
            afficherToast("Erreur lors du traitement de la réponse de connexion.");
        }
    }

    private void sauvegarderSession(String cleanBase, String token) {
        stockageSession.sauvegarderTokenSecurise(token);
        stockageSession.sauvegarderUrlEtHistorique(cleanBase);
    }

    private void envoyerRequeteUtilisateur(String baseUrl, String token, String login,
                                           Response.Listener<Utilisateur> successListener,
                                           Response.ErrorListener errorListener) {

        String urlUsers = buildUsersUrl(baseUrl, login);

        JsonArrayRequest requeteUsers = new JsonArrayRequest(
                Request.Method.GET,
                urlUsers,
                null,
                reponseArray -> traiterReponseUsers(reponseArray, successListener),
                errorListener
        ) {
            @Override
            public Map<String, String> getHeaders() {
                return buildDolibarrHeaders(token);
            }
        };

        requeteUsers.setShouldCache(false);
        getFileRequete().add(requeteUsers);
    }

    private String buildUsersUrl(String baseUrl, String login) {
        return Uri.parse(baseUrl)
                  .buildUpon()
                  .appendPath("users")
                  .appendQueryParameter("sortfield", "t.rowid")
                  .appendQueryParameter("sortorder", "ASC")
                  .appendQueryParameter("limit", "100")
                  .appendQueryParameter("sqlfilters", buildUsersSqlFilter(login)) // pas d'espace initial
                  .build()
                  .toString();
    }

    private String buildUsersSqlFilter(String login) {
        return "login:like:" + login;
    }

    private void traiterReponseUsers(JSONArray reponseArray, Response.Listener<Utilisateur> successListener) {
        try {
            Utilisateur utilisateur = extrairePremierUtilisateur(reponseArray);
            if (utilisateur == null) {
                afficherToast("Utilisateur introuvable (login non reconnu).");
                return;
            }
            successListener.onResponse(utilisateur);

        } catch (JSONException e) {
            afficherToast("Erreur lors du traitement des données utilisateur.");
        }
    }

    private String extraireToken(JSONObject response) throws JSONException {
        if (response.has("token")) return response.optString("token", null);
        if (response.has("apikey")) return response.optString("apikey", null);

        JSONObject success = response.optJSONObject("success");
        if (success == null) return null;

        if (success.has("token")) return success.optString("token", null);
        if (success.has("apikey")) return success.optString("apikey", null);

        return null;
    }

    private Utilisateur extrairePremierUtilisateur(JSONArray array) throws JSONException {
        if (array == null || array.length() == 0) return null;
        JSONObject obj = array.getJSONObject(0);
        return new Utilisateur(obj);
    }

    // ---------------------------------------------------------------------
    // Utils (courts et réutilisables)
    // ---------------------------------------------------------------------
    private String nettoyerBaseUrl(String baseUrl) {
        if (baseUrl == null) return "";
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    private Map<String, String> buildDolibarrHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Accept", "application/json");
        headers.put("DOLAPIKEY", token);
        return headers;
    }

    public String messageLisibleVolley(String prefix, VolleyError error) {
        if (error == null) return prefix;

        if (error.networkResponse != null) {
            int code = error.networkResponse.statusCode;
            if (code == 401 || code == 403) return "Identifiant ou mot de passe incorrect.";
            if (code >= 500) return "Serveur indisponible. Réessayez plus tard.";
            return prefix + " (HTTP " + code + ")";
        }
        return "Problème réseau. Vérifiez votre connexion et l’URL de l’API.";
    }

    private void afficherToast(String message) {
        Toast.makeText(appContext, message, Toast.LENGTH_LONG).show();
    }
}