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

public class AuthentificationService {

    private final Context appContext;
    private final StockageSession stockageSession;

    private ApiService apiService;

    private RequestQueue fileRequete; // singleton "app" via getter

    public AuthentificationService(Context context, StockageSession stockageSession) {
        this.appContext = context.getApplicationContext();
        this.stockageSession = stockageSession;
        this.apiService = new ApiService(context);
    }

    /**
     * Style "cours" : on envoie la requête, et on délègue le traitement dans des méthodes dédiées.
     * - successListener : reçoit l'utilisateur connecté
     * - errorListener : reçoit l'erreur volley (réseau/HTTP)
     */
    public void seConnecter(String baseUrl, String login, String motDePasse,
                            Response.Listener<Utilisateur> successListener,
                            Response.ErrorListener errorListener) {

        String cleanBase = apiService.nettoyerBaseUrl(baseUrl);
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
                apiService.afficherToast("Impossible de récupérer le token (réponse serveur inattendue).");
                return;
            }

            sauvegarderSession(cleanBase, token);

            envoyerRequeteUtilisateur(cleanBase, token, login, successListener, errorListener);

        } catch (JSONException e) {
            apiService.afficherToast("Erreur lors du traitement de la réponse de connexion.");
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
                return apiService.buildDolibarrHeaders(token);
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

    private void traiterReponseUsers(JSONArray reponseArray,
                                     Response.Listener<Utilisateur> successListener) {

        Utilisateur utilisateur = null;
        boolean erreur = false;

        try {
            utilisateur = extraireUtilisateur(reponseArray);
            if (utilisateur == null) {
                apiService.afficherToast("Utilisateur introuvable (login non reconnu).");
                erreur = true;
            }
        } catch (JSONException e) {
            apiService.afficherToast("Erreur lors du traitement des données utilisateur.");
            erreur = true;
        }

        if (!erreur) {
            successListener.onResponse(utilisateur);
        }
    }

    private String extraireToken(JSONObject response) throws JSONException {

        String token = null;
        JSONObject success = null;

        if (response.has("token")) { // TODO qu'une seule condition
            token = response.optString("token", null);
        } else if (response.has("apikey")) {
            token = response.optString("apikey", null);
        } else if (response.has("success")) {
            success = response.optJSONObject("success");

            if (success != null) {
                if (success.has("token")) {
                    token = success.optString("token", null);
                } else if (success.has("apikey")) {
                    token = success.optString("apikey", null);
                }
            }
        }

        return token;
    }

    private Utilisateur extraireUtilisateur(JSONArray array) throws JSONException {

        Utilisateur utilisateur = null;
        JSONObject objetUtilisateur = null;

        if (array != null) {
            if (array.length() > 0) {
                objetUtilisateur = array.getJSONObject(0);
                utilisateur = new Utilisateur(objetUtilisateur);
            }
        }

        return utilisateur;
    }
}