/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * Api.java
 */
package fr.dolorders.modele.api;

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

import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.security.GeneralSecurityException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import fr.dolorders.modele.objet.Utilisateur;

/**
 * Gestionnaire centralisé des communications réseau avec l'ERP Dolibarr.
 * <p>
 * Cette classe implémente le pattern <b>Singleton</b> pour garantir une file d'attente
 * de requêtes unique (via Volley) au sein de l'application.
 * </p>
 * <p>
 * Responsabilités principales :
 * <ul>
 * <li>Authentification et gestion de session.</li>
 * <li>Récupération des données métier (Utilisateurs, Logos, etc.).</li>
 * <li>Persistance sécurisée des données sensibles (Token API) via {@link EncryptedSharedPreferences}.</li>
 * <li>Mémorisation de l'identité utilisateur pour l'accueil en mode hors-ligne.</li>
 * </ul>
 * </p>
 *
 * @author THIERRY Erwan
 */
public class Api {

    private Context context;
    private RequestQueue queue;

    /** Instance unique du Singleton API. */
    private static Api instance;

    /* --- Constantes de Persistance --- */
    /** Nom du fichier de préférences standard (URL, options non sensibles). */
    private static final String PREFS_NAME = "DolOrdersPrefs";
    /** Clé pour l'historique des URLs saisies. */
    private static final String KEY_URL_LIST = "url_list";
    /** Clé pour l'URL actuellement active. */
    private static final String KEY_CURRENT_URL = "current_url";
    /** Clé pour le nom de famille de l'utilisateur (affichage offline). */
    private static final String KEY_USER_NOM = "user_nom";
    /** Clé pour le prénom de l'utilisateur (affichage offline). */
    private static final String KEY_USER_PRENOM = "user_prenom";

    /** Nom du fichier de préférences chiffrées (Token API). */
    private static final String SECURE_PREFS_NAME = "SecureTokens";
    /** Clé pour le token d'authentification. */
    private static final String KEY_TOKEN = "api_token";

    /**
     * Interface de rappel (Callback) pour la connexion.
     * Permet de notifier l'interface utilisateur du résultat de l'opération asynchrone.
     */
    public interface ConnexionListener {
        void onResultat(boolean succes, Utilisateur utilisateur, String message);
    }

    /**
     * Interface de rappel pour le chargement des ressources graphiques (Logo).
     */
    public interface LogoListener {
        void onLogoRecu(Bitmap bitmap);

        void onError(String message);
    }

    /**
     * Point d'accès global au Singleton Api.
     * La méthode est synchronisée pour assurer la sécurité des threads lors de l'initialisation.
     *
     * @param context Contexte de l'application (utilisé pour instancier Volley).
     * @return L'instance unique de l'API.
     */
    public static synchronized Api getInstance(Context context) {
        if (instance == null) {
            instance = new Api(context);
        }
        return instance;
    }

    /**
     * Constructeur privé (Singleton).
     * Initialise la file d'attente Volley.
     *
     * @param context Contexte de l'application.
     */
    public Api(Context context) {
        this.context = context;
        this.queue = Volley.newRequestQueue(context);
    }

    /**
     * Constructeur dédié aux tests unitaires/instrumentés.
     * Permet l'injection de dépendances (Mock de la RequestQueue).
     *
     * @param queue La file d'attente (Mock ou réelle).
     * @param context Contexte (Mock ou réel).
     */
    public Api(RequestQueue queue, Context context) {
        this.queue = queue;
        this.context = context;
    }

    /**
     * Authentifie l'utilisateur auprès du serveur Dolibarr.
     * <p>
     * Processus en chaîne :
     * 1. Appel de l'endpoint /login.
     * 2. Si succès (200 OK) : Sauvegarde sécurisée du token et de l'URL.
     * 3. Appel automatique de {@link #recupererInfosUtilisateur} pour obtenir le profil complet.
     * </p>
     *
     * @param url L'URL de base de l'API (ex: http://mon-dolibarr/api/index.php/).
     * @param identifiant Login de l'utilisateur.
     * @param motDePasse Mot de passe de l'utilisateur.
     * @param listener Callback pour gérer la réponse UI.
     */
    public void seConnecter(String url, String identifiant, String motDePasse, final ConnexionListener listener) {

        // Construction de l'URL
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
                                // Étape 1 validée : On sécurise la session
                                sauvegarderSession(url, token);

                                // Étape 2 : On charge les données métier de l'utilisateur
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
     * Déconnecte l'utilisateur en supprimant les données de session (Token, Identité).
     * <p>
     * Note : On ne supprime pas l'URL ni l'historique pour faciliter la reconnexion.
     * </p>
     */
    public void seDeconnecter() {
        // 1. Suppression des données non sensibles (Nom/Prénom)
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .remove(KEY_USER_NOM)
                .remove(KEY_USER_PRENOM)
                // On garde l'URL courante pour qu'elle soit pré-remplie au retour
                .apply();

        // 2. Suppression du Token sécurisé
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences securePrefs = EncryptedSharedPreferences.create(
                    SECURE_PREFS_NAME,
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );

            securePrefs.edit().remove(KEY_TOKEN).apply();
            Log.d("SECURITY", "Token supprimé. Session fermée.");

        } catch (GeneralSecurityException | IOException e) {
            Log.e("SECURITY_ERROR", "Erreur lors de la suppression du token : " + e.getMessage());
        }
    }

    /**
     * Récupère les détails du profil utilisateur via un filtre SQL sur le login.
     * <p>
     * Note technique : Utilisation de {@link com.android.volley.toolbox.JsonArrayRequest} car
     * l'endpoint /users avec filtres retourne un tableau JSON, même pour un résultat unique.
     * </p>
     *
     * @param baseUrl URL de l'API.
     * @param token Jeton d'authentification (DOLAPIKEY).
     * @param login Identifiant pour le filtre SQL.
     * @param listener Callback final de la procédure de connexion.
     */
    private void recupererInfosUtilisateur(String baseUrl, String token, String login, ConnexionListener listener) {

        String urlUser = baseUrl + "users?sqlfilters=(t.login:=:'" + login + "')";

        com.android.volley.toolbox.JsonArrayRequest requeteUser = new com.android.volley.toolbox.JsonArrayRequest(
                Request.Method.GET,
                urlUser,
                null,
                response -> {
                    try {
                        if (response.length() > 0) {
                            JSONObject userJson = response.getJSONObject(0);
                            Utilisateur user = new Utilisateur(userJson);

                            // Sauvegarde de l'identité pour le prochain démarrage (Mode Hors Connexion)
                            // Assurez-vous que votre classe Utilisateur possède bien les méthodes getNom() et getPrenom()
                            sauvegarderIdentite(user.getNom(), user.getPrenom());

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
            /** Injection du token dans les headers HTTP */
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = new HashMap<>();
                headers.put("DOLAPIKEY", token);
                return headers;
            }
        };

        queue.add(requeteUser);
    }

    /**
     * Récupère le logo de l'entreprise.
     * <p>
     * MODIFICATION : Au lieu de demander la configuration (bloquée pour les non-admins),
     * on tente de télécharger directement le fichier standard "logo.png".
     * </p>
     */
    public void recupererLogoEntreprise(String baseUrl, String token, final LogoListener listener) {
        // On force le nom du fichier par défaut de Dolibarr
        String nomFichierForce = "logo.png";

        // On appelle directement la méthode de téléchargement
        telechargerContenuLogo(baseUrl, token, nomFichierForce, listener);
    }

    /**
     * Télécharge le contenu d'un fichier image via l'API Document de Dolibarr.
     * <p>
     * Cette méthode décode le JSON { "content": "BASE64..." } renvoyé par Dolibarr.
     * </p>
     */
    private void telechargerContenuLogo(String baseUrl, String token, String filename, final LogoListener listener) {

        // On construit l'URL pour pointer vers le dossier "logos/"
        String urlDownload = baseUrl + "documents/download"
                + "?modulepart=mycompany"
                + "&original_file=logos/" + filename
                + "&DOLAPIKEY=" + token;

        JsonObjectRequest requestDownload = new JsonObjectRequest(Request.Method.GET, urlDownload, null,
                response -> {
                    try {
                        // 1. Extraction du contenu Base64 depuis le JSON
                        if (response.has("content")) {
                            String contentBase64 = response.getString("content");

                            // 2. Décodage Base64 -> Tableau d'octets
                            byte[] decodedString = android.util.Base64.decode(contentBase64, android.util.Base64.DEFAULT);

                            // 3. Conversion Octets -> Image (Bitmap)
                            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);

                            if (decodedByte != null) {
                                listener.onLogoRecu(decodedByte);
                            } else {
                                listener.onError("Erreur : Image impossible à décoder");
                            }
                        } else {
                            listener.onError("Erreur : Pas de contenu dans la réponse");
                        }

                    } catch (Exception e) {
                        Log.e("API", "Erreur décodage Base64", e);
                        listener.onError("Erreur lecture image");
                    }
                },
                error -> {
                    // Si on a une erreur 404, c'est que le logo ne s'appelle pas "logo.png"
                    if (error.networkResponse != null && error.networkResponse.statusCode == 404) {
                        listener.onError("Fichier logo.png introuvable sur le serveur");
                    } else {
                        listener.onError("Erreur téléchargement : " + error.getMessage());
                    }
                }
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

    // ==========================================
    // ======= GESTION DE LA PERSISTANCE ========
    // ==========================================

    /**
     * Orchestre la sauvegarde des informations de session.
     *
     * @param url L'URL validée.
     * @param token Le token validé.
     */
    private void sauvegarderSession(String url, String token) {
        sauvegarderUrlActuelle(url);
        stockerTokenChiffre(token);
    }

    /**
     * Sauvegarde l'URL courante dans les préférences standard et l'ajoute à l'historique.
     * L'historique permet de proposer de l'autocomplétion sur l'écran de connexion.
     */
    private void sauvegarderUrlActuelle(String url) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // 1. Sauvegarde de l'URL active
        editor.putString(KEY_CURRENT_URL, url);

        // 2. Gestion de l'historique (Set<String>)
        Set<String> setUrls = prefs.getStringSet(KEY_URL_LIST, new HashSet<>());
        Set<String> nouveauSet = new HashSet<>(setUrls); // Copie mutable pour modification
        if (!nouveauSet.contains(url)) {
            nouveauSet.add(url);
            editor.putStringSet(KEY_URL_LIST, nouveauSet);
        }

        editor.apply();
    }

    /**
     * Sauvegarde l'identité de l'utilisateur (Nom/Prénom) dans les préférences standard.
     * <p>
     * Ces informations sont utilisées lors du redémarrage de l'application en mode "connecté"
     * ou "hors-ligne" pour personnaliser l'accueil sans requêter le serveur.
     * </p>
     *
     * @param nom Le nom de famille de l'utilisateur.
     * @param prenom Le prénom de l'utilisateur.
     */
    public void sauvegarderIdentite(String nom, String prenom) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_USER_NOM, nom)
                .putString(KEY_USER_PRENOM, prenom)
                .apply();
    }

    /**
     * Stocke le token d'API de manière sécurisée en utilisant {@link EncryptedSharedPreferences}.
     * <p>
     * Ceci est crucial pour la sécurité : le token n'est pas stocké en clair dans le système de fichiers,
     * mais chiffré via une clé gérée par le Keystore Android (AES256).
     * </p>
     *
     * @param token Le token API à protéger.
     */
    private void stockerTokenChiffre(String token) {
        try {
            // Création ou récupération de la clé maître (MasterKey)
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);

            SharedPreferences securePrefs = EncryptedSharedPreferences.create(
                    SECURE_PREFS_NAME,
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );

            securePrefs.edit().putString(KEY_TOKEN, token).apply();
            Log.d("SECURITY", "Token stocké de manière sécurisée.");
        } catch (GeneralSecurityException | IOException e) {
            Log.e("SECURITY_ERROR", "Impossible de stocker le token : " + e.getMessage());
        }
    }


    /**
     * Récupère l'URL de l'API actuellement configurée.
     * @return L'URL sous forme de chaîne, ou null si aucune configuration.
     */
    public String getUrlEnregistree() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_CURRENT_URL, null);
    }

    /**
     * Récupère et déchiffre le Token API stocké.
     *
     * @return Le token en clair, ou null en cas d'erreur de déchiffrement ou d'absence.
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

    /**
     * Récupère le nom de famille de l'utilisateur stocké localement.
     * @return Le nom, ou une chaîne vide si absent.
     */
    public String getNomEnregistre() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_USER_NOM, "");
    }

    /**
     * Récupère le prénom de l'utilisateur stocké localement.
     * @return Le prénom, ou une chaîne vide si absent.
     */
    public String getPrenomEnregistre() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_USER_PRENOM, "");
    }
}