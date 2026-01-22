/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * FichierUtilitaire.java
 */
package fr.dolorders.utilitaire;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.security.GeneralSecurityException;
import java.util.HashSet;
import java.util.Set;

/**
 * Utilitaire de persistance des données locales.
 * <p>
 * Cette classe regroupe toutes les opérations d'Entrée/Sortie (I/O) :
 * <ul>
 * <li>Lecture/Écriture de fichiers internes bruts.</li>
 * <li>Gestion des Préférences partagées standards (URL, Historique, Identité).</li>
 * <li>Gestion des Préférences chiffrées (Token API).</li>
 * </ul>
 * </p>
 */
public final class FichierUtilitaire {

    // --- Constantes pour les SharedPreferences ---
    private static final String PREFS_NAME = "DolOrdersPrefs";
    private static final String SECURE_PREFS_NAME = "SecureTokens";

    // Clés de stockage
    private static final String KEY_URL_LIST = "url_list";
    private static final String KEY_CURRENT_URL = "current_url";
    private static final String KEY_USER_NOM = "user_nom";
    private static final String KEY_USER_PRENOM = "user_prenom";
    private static final String KEY_TOKEN = "api_token";

    /**
     * Constructeur privé pour empêcher l'instanciation.
     */
    private FichierUtilitaire() {
    }

    /**
     * Lit le contenu d'un fichier interne.
     * Si le fichier n'existe pas, retourne une chaîne vide.
     *
     * @param context contexte Android
     * @param nomFichier nom du fichier à lire
     * @return contenu du fichier ou chaîne vide
     * @throws IOException erreur I/O autre que fichier absent
     */
    public static String lireFichier(Context context, String nomFichier)
            throws IOException {
        String contenu = "";

        try {
            FileInputStream flux = context.openFileInput(nomFichier);
            BufferedReader br = new BufferedReader(
                    new InputStreamReader(flux)
            );

            StringBuilder sb = new StringBuilder();
            String ligne = br.readLine();

            while (ligne != null) {
                sb.append(ligne);
                ligne = br.readLine();
            }

            flux.close();
            contenu = sb.toString();
        } catch (FileNotFoundException e) {
            contenu = "";
        }

        return contenu;
    }

    /**
     * Écrit un contenu dans un fichier interne.
     * Le fichier est créé s'il n'existe pas et écrasé sinon.
     *
     * @param context contexte Android
     * @param nomFichier nom du fichier à écrire
     * @param contenu contenu à enregistrer
     * @throws IOException erreur d'écriture
     */
    public static void ecrireFichier(Context context, String nomFichier, String contenu)
            throws IOException {
        FileOutputStream fichier = context.openFileOutput(
                nomFichier, Context.MODE_PRIVATE
        );
        fichier.write(contenu.getBytes());
        fichier.close();
    }

    /**
     * Sauvegarde l'URL actuelle et met à jour l'historique des URLs saisies.
     *
     * @param context Le contexte de l'application.
     * @param url L'URL validée à enregistrer.
     */
    public static void sauvegarderUrlEtHistorique(Context context, String url) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // 1. Sauvegarde de l'URL active
        editor.putString(KEY_CURRENT_URL, url);

        // 2. Mise à jour de l'historique (Set<String>)
        // Note : On doit créer une nouvelle instance de HashSet pour modifier le Set retourné par les prefs
        Set<String> setUrls = prefs.getStringSet(KEY_URL_LIST, new HashSet<>());
        Set<String> nouveauSet = new HashSet<>(setUrls);

        if (!nouveauSet.contains(url)) {
            nouveauSet.add(url);
            editor.putStringSet(KEY_URL_LIST, nouveauSet);
        }

        editor.apply();
    }

    /**
     * Récupère l'URL actuellement configurée.
     * @return L'URL, ou null si aucune n'est enregistrée.
     */
    public static String getUrlCourante(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_CURRENT_URL, null);
    }

    /**
     * Récupère la liste complète des URLs précédemment utilisées (pour l'autocomplétion).
     */
    public static Set<String> getHistoriqueUrls(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getStringSet(KEY_URL_LIST, new HashSet<>());
    }

    /**
     * Sauvegarde l'identité de l'utilisateur pour l'affichage hors-ligne.
     */
    public static void sauvegarderIdentite(Context context, String nom, String prenom) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_USER_NOM, nom)
                .putString(KEY_USER_PRENOM, prenom)
                .apply();
    }

    /**
     * Retourne le nom de famille stocké.
     */
    public static String getNom(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_USER_NOM, "");
    }

    /**
     * Retourne le prénom stocké.
     */
    public static String getPrenom(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_USER_PRENOM, "");
    }

    /**
     * Supprime les informations d'identité (Lors de la déconnexion).
     */
    public static void effacerIdentite(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .remove(KEY_USER_NOM)
                .remove(KEY_USER_PRENOM)
                .apply();
    }

    // ========================================================================
    // =============== MÉTHODES SÉCURISÉES (EncryptedSharedPreferences) =======
    // ========================================================================

    /**
     * Stocke le token d'API de manière chiffrée.
     * Utilise le Keystore Android pour générer une clé maître.
     *
     * @param context Contexte Android.
     * @param token Le token API à protéger.
     */
    public static void stockerTokenSecurise(Context context, String token) {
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
            Log.d("FichierUtilitaire", "Token stocké de manière sécurisée.");

        } catch (GeneralSecurityException | IOException e) {
            Log.e("FichierUtilitaire", "Erreur critique : Impossible de stocker le token : " + e.getMessage());
        }
    }

    /**
     * Récupère le token déchiffré.
     *
     * @param context Contexte Android.
     * @return Le token en clair, ou null si absent/erreur.
     */
    public static String lireTokenSecurise(Context context) {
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
            Log.e("FichierUtilitaire", "Erreur critique : Impossible de lire le token : " + e.getMessage());
            return null;
        }
    }

    /**
     * Supprime le token sécurisé (Déconnexion).
     */
    public static void effacerTokenSecurise(Context context) {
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
            Log.d("FichierUtilitaire", "Token supprimé.");

        } catch (GeneralSecurityException | IOException e) {
            Log.e("FichierUtilitaire", "Erreur lors de la suppression du token.");
        }
    }
}