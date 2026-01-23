/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * AuthentificationService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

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

import fr.dolorders.modele.entite.Utilisateur;
import fr.dolorders.modele.stockage.StockageSession;

public final class AuthentificationService {

    private static final String TAG = "AuthentificationService";

    private final RequestQueue queue;
    private final StockageSession stockageSession;

    public AuthentificationService(Context context, StockageSession stockageSession) {
        this.queue = Volley.newRequestQueue(context.getApplicationContext());
        this.stockageSession = stockageSession;
    }

    public interface AuthCallback {
        void onSuccess(Utilisateur utilisateur);
        void onError(String messageUtilisateur, Exception detail);
    }

    public void seConnecter(String baseUrl, String login, String motDePasse, AuthCallback callback) {
        String cleanBase = nettoyerBaseUrl(baseUrl);

        // 1) LOGIN -> token
        String urlLogin = Uri.parse(cleanBase)
                .buildUpon()
                .appendPath("login")
                .appendQueryParameter("login", login)
                .appendQueryParameter("password", motDePasse)
                .build()
                .toString();

        Log.d(TAG, "Requête login: " + urlLogin.replaceAll("password=[^&]+", "password=***"));

        JsonObjectRequest loginReq = new JsonObjectRequest(
                Request.Method.GET,
                urlLogin,
                null,
                response -> {
                    try {
                        Log.d(TAG, "Requête login: " + urlLogin.replaceAll("password=[^&]+", "password=***"));

                        String token = extraireToken(response);
                        if (token == null || token.isEmpty()) {
                            callback.onError("Impossible de récupérer le token (réponse serveur inattendue).", null);
                            return;
                        }

                        Log.d(TAG, "Token récupéré: " + token);

                        // Sauvegarde session (simple)
                        stockageSession.sauvegarderTokenSecurise(token);
                        stockageSession.sauvegarderUrlEtHistorique(cleanBase);

                        // 2) USERS -> utilisateur connecté
                        recupererUtilisateur(cleanBase, token, login, callback);

                    } catch (Exception e) {
                        callback.onError("Erreur lors du traitement de la réponse de connexion.", e);
                    }
                },
                error -> callback.onError(messageLisibleVolley("Connexion impossible.", error), error)
        );

        queue.add(loginReq);
    }

    private void recupererUtilisateur(String baseUrl, String token, String login, AuthCallback callback) {
        // Exemple: /users?sortfield=t.rowid&sortorder=ASC&limit=100&sqlfilters= login:like:doldev
        String urlUsers = Uri.parse(baseUrl)
                .buildUpon()
                .appendPath("users")
                .appendQueryParameter("sortfield", "t.rowid")
                .appendQueryParameter("sortorder", "ASC")
                .appendQueryParameter("limit", "100")
                .appendQueryParameter("sqlfilters", " login:like:" + login)
                .build()
                .toString();

        Log.d(TAG, "Requête users: " + urlUsers);

        JsonArrayRequest usersReq = new JsonArrayRequest(
                Request.Method.GET,
                urlUsers,
                null,
                response -> {
                    try {
                        Log.d(TAG, "Réponse users JSON: " + response);

                        Utilisateur utilisateur = extrairePremierUtilisateur(response);
                        if (utilisateur == null) {
                            callback.onError("Utilisateur introuvable (login non reconnu).", null);
                            return;
                        }

                        callback.onSuccess(utilisateur);

                    } catch (Exception e) {
                        callback.onError("Erreur lors du traitement des données utilisateur.", e);
                    }
                },
                error -> callback.onError(messageLisibleVolley("Impossible de récupérer l'utilisateur.", error), error)
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                headers.put("Accept", "application/json");
                headers.put("DOLAPIKEY", token);
                return headers;
            }
        };

        queue.add(usersReq);
    }

    private String nettoyerBaseUrl(String baseUrl) {
        // Ton baseUrl doit ressembler à: https://dolorders.fr/htdocs/api/index.php
        // On supprime un éventuel "/" final
        if (baseUrl.endsWith("/")) return baseUrl.substring(0, baseUrl.length() - 1);
        return baseUrl;
    }

    private String extraireToken(JSONObject response) throws JSONException {
        if (response.has("token")) return response.optString("token", null);
        if (response.has("apikey")) return response.optString("apikey", null);
        if (response.has("success")) {
            JSONObject success = response.optJSONObject("success");
            if (success != null) {
                if (success.has("token")) return success.optString("token", null);
                if (success.has("apikey")) return success.optString("apikey", null);
            }
        }
        return null;
    }

    private Utilisateur extrairePremierUtilisateur(JSONArray array) throws JSONException {
        if (array == null || array.length() == 0) return null;

        JSONObject obj = array.getJSONObject(0);

        return new Utilisateur(obj);
    }

    private String messageLisibleVolley(String prefix, VolleyError error) {
        // Simple et clair pour l’utilisateur
        if (error == null) return prefix;
        if (error.networkResponse != null) {
            int code = error.networkResponse.statusCode;
            if (code == 401 || code == 403) return "Identifiant ou mot de passe incorrect.";
            if (code >= 500) return "Serveur indisponible. Réessayez plus tard.";
            return prefix + " (HTTP " + code + ")";
        }
        return "Problème réseau. Vérifiez votre connexion et l’URL de l’API.";
    }
}
