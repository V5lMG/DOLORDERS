/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * Api.java
 */
package fr.dolorders.modele.objet;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;
import android.widget.ImageView;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Objet technique responsable de l'exécution des requêtes HTTP.
 * <p>
 * Cette classe agit comme un wrapper autour de la librairie <b>Volley</b>.
 * Elle est agnostique du métier : elle ne sait pas ce qu'est un "Client" ou une "Commande".
 * Elle sait uniquement envoyer des requêtes GET/POST avec un Token d'authentification.
 * </p>
 *
 * @author THIERRY Erwan
 */
public class Api {

    private static final String TAG = "API_TECHNIQUE";

    // File d'attente unique pour toute l'application (Pattern Singleton technique)
    private static RequestQueue requestQueue;

    private Context context;

    /**
     * Interface générique pour les retours de requêtes JSON (Objet unique).
     */
    public interface ApiJsonListener {
        void onSuccess(JSONObject jsonObject);
        void onError(String message);
    }

    /**
     * Interface générique pour les retours de requêtes JSON (Tableaux/Listes).
     */
    public interface ApiJsonArrayListener {
        void onSuccess(JSONArray jsonArray);
        void onError(String message);
    }

    /**
     * Interface générique pour les retours de requêtes Image (Bitmap).
     */
    public interface ApiImageListener {
        void onImageRecue(Bitmap bitmap);
        void onError(String message);
    }

    /**
     * Constructeur.
     * Initialise la file d'attente Volley si elle n'existe pas encore.
     *
     * @param context Le contexte de l'application (nécessaire pour le réseau).
     */
    public Api(Context context) {
        this.context = context;
        if (requestQueue == null) {
            requestQueue = Volley.newRequestQueue(context.getApplicationContext());
        }
    }

    /**
     * Exécute une requête GET attendant un Objet JSON ({...}).
     *
     * @param url L'URL de base (ex: https://monsite.com/api/index.php/).
     * @param token Le token API (DOLAPIKEY) pour l'authentification.
     * @param parametres La fin de l'URL (ex: "login?login=admin&password=...").
     * @param listener Le callback pour gérer la réponse.
     */
    public void executeRequestJsonObject(String url, String token, String parametres, ApiJsonListener listener) {

        String urlComplete = url + parametres;
        Log.d(TAG, "GET (Object) -> " + urlComplete);

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, urlComplete, null,
                response -> listener.onSuccess(response),
                error -> {
                    String msg = "Erreur réseau : " + error.getMessage();
                    if (error.networkResponse != null) {
                        msg += " (Code " + error.networkResponse.statusCode + ")";
                    }
                    Log.e(TAG, msg);
                    listener.onError(msg);
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return getAuthHeaders(token);
            }
        };

        addToQueue(request);
    }

    /**
     * Exécute une requête GET attendant un Tableau JSON ([...]).
     *
     * @param url L'URL de base.
     * @param token Le token API.
     * @param parametres La fin de l'URL (ex: "users?sqlfilters=...").
     * @param listener Le callback pour gérer la réponse.
     */
    public void executeRequestJsonArray(String url, String token, String parametres, ApiJsonArrayListener listener) {

        String urlComplete = url + parametres;
        Log.d(TAG, "GET (Array) -> " + urlComplete);

        JsonArrayRequest request = new JsonArrayRequest(Request.Method.GET, urlComplete, null,
                response -> listener.onSuccess(response),
                error -> {
                    String msg = "Erreur réseau : " + error.getMessage();
                    Log.e(TAG, msg);
                    listener.onError(msg);
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return getAuthHeaders(token);
            }
        };

        addToQueue(request);
    }

    /**
     * Exécute une requête pour télécharger une Image.
     * Utilise ImageRequest de Volley qui gère le décodage automatique.
     *
     * @param url L'URL de base.
     * @param token Le token API.
     * @param parametres Le chemin vers l'image (ex: "documents/download?...").
     * @param listener Le callback pour recevoir le Bitmap.
     */
    public void executeRequestImage(String url, String token, String parametres, ApiImageListener listener) {

        String urlComplete = url + parametres;
        Log.d(TAG, "GET (Image) -> " + urlComplete);

        // Configuration : URL, Listener Succès, MaxWidth (0=orig), MaxHeight (0=orig), Config Couleur, Listener Erreur
        ImageRequest request = new ImageRequest(urlComplete,
                bitmap -> listener.onImageRecue(bitmap),
                0, 0, ImageView.ScaleType.CENTER_INSIDE, Bitmap.Config.RGB_565,
                error -> {
                    String msg = "Erreur image : " + error.getMessage();
                    if (error.networkResponse != null) {
                        msg += " (Code " + error.networkResponse.statusCode + ")";
                    }
                    listener.onError(msg);
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return getAuthHeaders(token);
            }
        };

        addToQueue(request);
    }

    /**
     * Génère les headers standards pour l'authentification Dolibarr.
     *
     * @param token La clé API.
     * @return La Map contenant le header DOLAPIKEY.
     */
    private Map<String, String> getAuthHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        if (token != null && !token.isEmpty()) {
            headers.put("DOLAPIKEY", token);
        }
        return headers;
    }

    /**
     * Ajoute la requête à la file d'attente avec une politique de retry standard.
     */
    private <T> void addToQueue(Request<T> request) {
        // Timeout de 10 secondes pour éviter les erreurs sur connexions lentes
        request.setRetryPolicy(new DefaultRetryPolicy(
                10000,
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));

        requestQueue.add(request);
    }
}