/*
 * Pas de copyright ni de droit d'auteur           29/12/2025
 * AuthentificationService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.modele.stockage.SessionStockage;

/**
 * Gère le processus d'authentification.
 * Centralise les appels réseau liés
 * à la connexion utilisateur et à la
 * récupération du profil associé.
 *
 * @author Valentin Munier-Génie
 */
public class AuthentificationService {

    /**
     * Contexte applicatif.
     */
    private final Context appContext;

    /**
     * Gestionnaire de session locale.
     */
    private final SessionStockage sessionStockage;

    /**
     * Service utilitaire API.
     */
    private final ApiService apiService;

    /**
     * Service utilitaire Fichier.
     */
    private final FichierService fichierService;

    /**
     * File de requêtes Volley.
     */
    private RequestQueue fileRequete;

    /**
     * Initialise le service
     * d'authentification.
     *
     * @param context contexte Android
     * @param sessionStockage stockage session
     */
    public AuthentificationService(Context context,
                                   SessionStockage sessionStockage) {
        this.appContext      = context.getApplicationContext();
        this.sessionStockage = sessionStockage;
        this.apiService      = new ApiService(context);
        this.fichierService  = new FichierService(context);
    }

    /**
     * Lance la procédure de connexion.
     * Enchaîne la récupération du token
     * puis des informations utilisateur.
     *
     * @param baseUrl URL de l'API
     * @param login identifiant
     * @param motDePasse mot de passe
     * @param successListener succès connexion
     * @param errorListener erreur Volley
     */
    public void seConnecter(String baseUrl,
                            String login,
                            String motDePasse,
                            Response.Listener<Utilisateur> successListener,
                            Response.ErrorListener errorListener) {

        String cleanBase = apiService.nettoyerBaseUrl(baseUrl);
        String urlLogin = buildLoginUrl(cleanBase,
                                        login,
                                        motDePasse);

        JsonObjectRequest requeteLogin =
                new JsonObjectRequest(
                        Request.Method.GET,
                        urlLogin,
                        null,
                        reponseJson
                            -> traiterReponseLogin(reponseJson,
                                                   cleanBase,
                                                   login,
                                                   successListener,
                                                   errorListener),
                        errorListener
                );

        requeteLogin.setShouldCache(false);
        getFileRequete().add(requeteLogin);
    }

    /**
     * Retourne la file de requêtes.
     * Initialise Volley si nécessaire.
     *
     * @return file de requêtes
     */
    private RequestQueue getFileRequete() {

        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }

        return fileRequete;
    }

    /**
     * Construit l'URL de connexion.
     *
     * @param baseUrl URL nettoyée
     * @param login identifiant
     * @param motDePasse mot de passe
     * @return URL complète
     */
    private String buildLoginUrl(String baseUrl,
                                 String login,
                                 String motDePasse) {

        return Uri.parse(baseUrl)
                .buildUpon()
                .appendPath("login")
                .appendQueryParameter("login", login)
                .appendQueryParameter("password", motDePasse)
                .build()
                .toString();
    }

    /**
     * Traite la réponse de connexion.
     * Extrait le token puis lance
     * la récupération utilisateur.
     *
     * @param reponseJson réponse JSON
     * @param cleanBase URL nettoyée
     * @param login identifiant
     * @param successListener succès
     * @param errorListener erreur
     */
    private void traiterReponseLogin(JSONObject reponseJson, String cleanBase,
                                     String login, Response.Listener<Utilisateur> successListener,
                                     Response.ErrorListener errorListener) {
        try {
            String token = extraireToken(reponseJson);

            if (token == null || token.isEmpty()) {
                apiService.afficherToast(R.string.auth_erreur_token);
                return;
            }

            sauvegarderSession(cleanBase, token);

            envoyerRequeteUtilisateur(
                    cleanBase,
                    token,
                    login,
                    successListener,
                    errorListener);

        } catch (JSONException e) {
            apiService.afficherToast(R.string.auth_erreur_traitement_reponse);
        }
    }

    /**
     * Sauvegarde les données
     * de session locales.
     *
     * @param baseUrl URL API
     * @param token token d'accès
     */
    private void sauvegarderSession(String baseUrl, String token) {

        sessionStockage.sauvegarderTokenSecurise(token);
        sessionStockage.sauvegarderUrlEtHistorique(baseUrl);
    }

    /**
     * Lance la requête utilisateur.
     *
     * @param baseUrl URL API
     * @param token token d'accès
     * @param login identifiant
     * @param successListener succès
     * @param errorListener erreur
     */
    private void envoyerRequeteUtilisateur(
            String baseUrl,
            String token,
            String login,
            Response.Listener<Utilisateur> successListener,
            Response.ErrorListener errorListener) {

        String urlUsers = buildUsersUrl(baseUrl, login);

        JsonArrayRequest requeteUsers =
                new JsonArrayRequest(
                        Request.Method.GET,
                        urlUsers,
                        null,
                        reponseArray ->
                                traiterReponseUsers(
                                        reponseArray,
                                        successListener),
                        errorListener) {

                    @Override
                    public Map<String, String> getHeaders() {
                        return apiService.buildDolibarrHeaders(token);
                    }
                };

        requeteUsers.setShouldCache(false);
        getFileRequete().add(requeteUsers);
    }

    /**
     * Construit l'URL utilisateur.
     *
     * @param baseUrl URL API
     * @param login identifiant
     * @return URL complète
     */
    private String buildUsersUrl(
            String baseUrl,
            String login) {

        return Uri.parse(baseUrl)
                  .buildUpon()
                  .appendPath("users")
                  .appendQueryParameter("sortfield", "t.rowid")
                  .appendQueryParameter("sortorder", "ASC")
                  .appendQueryParameter("limit", "100")
                  .appendQueryParameter("sqlfilters",buildUsersSqlFilter(login))
                  .build()
                  .toString();
    }

    /**
     * Construit le filtre SQL.
     *
     * @param login identifiant
     * @return filtre SQL
     */
    private String buildUsersSqlFilter(String login) {
        return "login:like:" + login;
    }

    /**
     * Traite la réponse utilisateur.
     *
     * @param reponseArray réponse JSON
     * @param successListener succès
     */
    private void traiterReponseUsers(
            JSONArray reponseArray,
            Response.Listener<Utilisateur> successListener) {

        Utilisateur utilisateur = null;
        boolean erreur = false;

        try {
            utilisateur = extraireUtilisateur(reponseArray);

            if (utilisateur == null) {
                apiService.afficherToast(R.string.auth_utilisateur_non_trouve);
                erreur = true;
            } else {
                fichierService.sauvegarderIdentite(utilisateur.getNom(), utilisateur.getPrenom());
            }

        } catch (JSONException e) {
            apiService.afficherToast(R.string.auth_erreur_traitement_utilisateur);
            erreur = true;
        }

        if (!erreur) {
            successListener.onResponse(utilisateur);
        }
    }

    /**
     * Extrait le token JSON.
     *
     * @param response réponse JSON
     * @return token ou null
     * @throws JSONException erreur JSON
     */
    private String extraireToken(JSONObject response)
            throws JSONException {

        String token = null;

        if (response != null) {
            JSONObject success = response.optJSONObject("success");

            if (success != null) {
                token = success.optString("token", null);
            }
        }

        return token;
    }

    /**
     * Extrait l'utilisateur JSON.
     *
     * @param array tableau JSON
     * @return utilisateur ou null
     * @throws JSONException erreur JSON
     */
    private Utilisateur extraireUtilisateur(JSONArray array) throws JSONException {

        Utilisateur utilisateur = null;

        if (array != null && array.length() > 0) {
            utilisateur = new Utilisateur(array.getJSONObject(0));
        }

        return utilisateur;
    }
}