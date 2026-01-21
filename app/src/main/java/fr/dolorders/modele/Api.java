/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * Api.java
 */
package fr.dolorders.modele;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;
import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.security.GeneralSecurityException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Api est la classe responsable de la communication entre l'application DolOrders
 * et le serveur Dolibarr.
 * <p>
 * Elle gère aussi désormais la persistance des données liées à la connexion
 * (Token chiffré, Historique des URLs).
 * </p>
 */
public class Api {

    private Context context;
    private RequestQueue queue;

    private static Api instance;

    // Constantes déplacées ici pour alléger le contrôleur
    private static final String PREFS_NAME = "DolOrdersPrefs";
    private static final String KEY_URL_LIST = "url_list";
    private static final String KEY_CURRENT_URL = "current_url"; // AJOUT : Pour savoir sur quelle URL on est connecté

    private static final String SECURE_PREFS_NAME = "SecureTokens";
    private static final String KEY_TOKEN = "api_token";

    /** * Interface simplifiée pour le retour vers le contrôleur.
     * Renvoie juste le résultat final : Succès ou Echec.
     */
    public interface ConnexionListener {
        void onResultat(boolean succes, Utilisateur utilisateur, String message);
    }

    public interface LogoListener {
        void onLogoRecu(Bitmap bitmap); // On renvoie l'image décodée
        void onError(String message);
    }

    public static synchronized Api getInstance(Context context) {
        if (instance == null) {
            instance = new Api(context);
        }
        return instance;
    }

    public Api(Context context) {
        this.context = context;
        this.queue = Volley.newRequestQueue(context);
    }

    /**
     * Constructeur pour les tests.
     */
    public Api(RequestQueue queue, Context context) {
        this.queue = queue;
        this.context = context;
    }

    /**
     * Tente la connexion, et si succès, sauvegarde automatiquement les données.
     */
    public void login(String url, String identifiant, String motDePasse, final ConnexionListener listener) {

        String urlComplete = url + "login?login=" + identifiant + "&password=" + motDePasse;

        Log.d("API", "Tentative de connexion à l'URL : " + urlComplete);

        JsonObjectRequest requeteVolley = new JsonObjectRequest(Request.Method.GET, urlComplete, null,
                response -> {
                    try {
                        if (response.has("success")) {
                            JSONObject successObject = response.getJSONObject("success");
                            int code = successObject.getInt("code");
                            String token = successObject.getString("token");
                            String message = successObject.getString("message");

                            if (code == 200 && !token.isEmpty()) {
                                // LOGIQUE MÉTIER DÉPLACÉE ICI
                                // On sauvegarde TOUT (Historique + URL Actuelle + Token)
                                sauvegarderSession(url, token);

                                recupererInfosUtilisateur(url, token, identifiant, listener);
                            } else {
                                listener.onResultat(false, null, "Code d'erreur : " + code);
                            }
                        } else {
                            listener.onResultat(false, null, "Format de réponse invalide");
                        }
                    } catch (JSONException e) {
                        listener.onResultat(false, null, "Erreur parsing Login");
                    }
                },
                error -> listener.onResultat(false, null, "Erreur Réseau Login : " + error.getMessage())
        );

        queue.add(requeteVolley);
    }

    /**
     * Méthode CORRIGÉE : Utilise JsonArrayRequest car l'API renvoie une liste [...]
     */
    private void recupererInfosUtilisateur(String baseUrl, String token, String login, ConnexionListener listener) {
        // L'URL reste la même
        String urlUser = baseUrl + "users?sqlfilters=(t.login:=:'" + login + "')";

        // ATTENTION : On utilise JsonArrayRequest ici (et non plus JsonObjectRequest)
        com.android.volley.toolbox.JsonArrayRequest requeteUser = new com.android.volley.toolbox.JsonArrayRequest(
                Request.Method.GET,
                urlUser,
                null,
                response -> { // 'response' est maintenant un JSONArray (une liste)
                    try {
                        if (response.length() > 0) {
                            // On prend le premier utilisateur de la liste (index 0)
                            JSONObject userJson = response.getJSONObject(0);

                            // Création de l'objet Java
                            Utilisateur user = new Utilisateur(userJson);

                            // Log.i("DOL_DEBUG", "API : Utilisateur trouvé -> " + user.toString());

                            // Succès !
                            listener.onResultat(true, user, "Connexion et récupération OK");
                        } else {
                            listener.onResultat(false, null, "Aucun utilisateur trouvé avec ce login");
                        }
                    } catch (JSONException e) {
                        listener.onResultat(false, null, "Erreur de lecture du JSON User");
                    }
                },
                error -> listener.onResultat(false, null, "Erreur Réseau User : " + error.getMessage())
        ) {
            // On n'oublie pas le Token dans les headers !
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = new HashMap<>();
                headers.put("DOLAPIKEY", token);
                return headers;
            }
        };

        queue.add(requeteUser);
    }

    public void recupererLogoEntreprise(String baseUrl, String token, final LogoListener listener) {
        // 1. D'abord on demande le nom du fichier
        String urlSetup = baseUrl + "setup/company";

        JsonObjectRequest requestSetup = new JsonObjectRequest(Request.Method.GET, urlSetup, null,
                response -> {
                    try {
                        String logoFilename = response.optString("logo", null);
                        if (logoFilename != null && !logoFilename.isEmpty()) {
                            // 2. Si on a le nom, on lance le téléchargement du contenu
                            telechargerContenuLogo(baseUrl, token, logoFilename, listener);
                        } else {
                            listener.onError("Aucun logo configuré");
                        }
                    } catch (Exception e) {
                        listener.onError("Erreur parsing setup: " + e.getMessage());
                    }
                },
                error -> listener.onError("Erreur réseau setup")
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                headers.put("DOLAPIKEY", token);
                return headers;
            }
        };
        queue.add(requestSetup);
    }

    // Méthode privée pour télécharger et décoder l'image
    private void telechargerContenuLogo(String baseUrl, String token, String filename, final LogoListener listener) {

        String urlDownload = baseUrl + "documents/download"
                + "?modulepart=mycompany"
                + "&original_file=logos/" + filename
                + "&DOLAPIKEY=" + token;

        JsonObjectRequest requestDownload = new JsonObjectRequest(Request.Method.GET, urlDownload, null,
                response -> {
                    try {
                        // C'est ici que la magie opère
                        String contentBase64 = response.getString("content");

                        // 1. On décode le Base64 en tableau d'octets (byte array)
                        byte[] decodedString = android.util.Base64.decode(contentBase64, android.util.Base64.DEFAULT);

                        // 2. On transforme les octets en Bitmap (Image)
                        Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);

                        // 3. On renvoie l'image à l'activité
                        if (decodedByte != null) {
                            listener.onLogoRecu(decodedByte);
                        } else {
                            listener.onError("Impossible de décoder l'image");
                        }

                    } catch (Exception e) {
                        Log.e("API", "Erreur décodage Base64", e);
                        listener.onError("Erreur lecture image");
                    }
                },
                error -> listener.onError("Erreur téléchargement image")
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                headers.put("DOLAPIKEY", token);
                return headers;
            }
        };
        queue.add(requestDownload);
    }

    // --- GESTION DE LA SAUVEGARDE ET RECUPERATION ---

    /**
     * Méthode centrale pour sauvegarder la session (URL + Token)
     */
    private void sauvegarderSession(String url, String token) {
        sauvegarderUrlActuelle(url);
        stockerTokenChiffre(token);
    }

    /**
     * Logique interne : Sauvegarde l'URL actuelle et met à jour l'historique
     */
    private void sauvegarderUrlActuelle(String url) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // 1. Sauvegarder l'URL courante (celle utilisée pour les prochains appels)
        editor.putString(KEY_CURRENT_URL, url);

        // 2. Mise à jour de l'historique (Set)
        Set<String> setUrls = prefs.getStringSet(KEY_URL_LIST, new HashSet<>());
        Set<String> nouveauSet = new HashSet<>(setUrls);
        if (!nouveauSet.contains(url)) {
            nouveauSet.add(url);
            editor.putStringSet(KEY_URL_LIST, nouveauSet);
        }

        editor.apply();
    }

    /**
     * Logique interne : Stockage chiffré du token
     */
    private void stockerTokenChiffre(String token) {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences securePrefs = EncryptedSharedPreferences.create(
                    SECURE_PREFS_NAME,
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            securePrefs.edit().putString(KEY_TOKEN, token).apply();
            Log.d("SECURITY", "Token stocké par l'API.");
        } catch (GeneralSecurityException | IOException e) {
            Log.e("SECURITY_ERROR", "Impossible de stocker le token : " + e.getMessage());
        }
    }

    // --- NOUVELLES METHODES PUBLIQUES POUR BASEACTIVITE ---

    /**
     * Récupère l'URL actuellement enregistrée
     */
    public String getUrlEnregistree() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_CURRENT_URL, null);
    }

    /**
     * Récupère le Token chiffré
     */
    public String getTokenEnregistre() {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences securePrefs = EncryptedSharedPreferences.create(
                    SECURE_PREFS_NAME,
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            return securePrefs.getString(KEY_TOKEN, null);
        } catch (GeneralSecurityException | IOException e) {
            Log.e("SECURITY_ERROR", "Impossible de lire le token : " + e.getMessage());
            return null;
        }
    }
}