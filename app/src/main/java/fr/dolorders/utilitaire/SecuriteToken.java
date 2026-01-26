/*
 * Pas de copyright ni de droit d'auteur           24/01/2026
 * SecuriteToken.java
 */
package fr.dolorders.utilitaire;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Utilitaire de gestion sécurisée du token API.
 * Responsabilité : stockage, lecture et suppression
 * du token via EncryptedSharedPreferences.
 *
 * @author Erwan Thierry
 */
public final class SecuriteToken {

    /** Nom des préférences sécurisées. */
    private static final String SECURE_PREFS_NAME = "SecureTokens";

    /** Clé de stockage du token API. */
    private static final String KEY_TOKEN = "api_token";

    /**
     * Stocke le token API de manière chiffrée.
     *
     * @param context contexte Android
     * @param token token API à sécuriser
     */
    public static void stockerTokenSecurise(Context context, String token) {
        try {
            String masterKeyAlias =
                    MasterKeys.getOrCreate(
                            MasterKeys.AES256_GCM_SPEC
                    );

            SharedPreferences securePrefs =
                    EncryptedSharedPreferences.create(
                            SECURE_PREFS_NAME,
                            masterKeyAlias,
                            context,
                            EncryptedSharedPreferences
                                    .PrefKeyEncryptionScheme
                                    .AES256_SIV,
                            EncryptedSharedPreferences
                                    .PrefValueEncryptionScheme
                                    .AES256_GCM
                    );

            securePrefs.edit()
                    .putString(KEY_TOKEN, token)
                    .apply();

            Log.d(
                    "FichierUtilitaire",
                    "Token stocké de manière sécurisée."
            );

        } catch (GeneralSecurityException | IOException e) {
            Log.e(
                    "FichierUtilitaire",
                    "Erreur critique : Impossible de stocker "
                            + "le token : " + e.getMessage()
            );
        }
    }

    /**
     * Récupère le token API déchiffré.
     *
     * @param context contexte Android
     * @return token en clair ou null
     */
    public static String lireTokenSecurise(Context context) {
        String token = null;

        try {
            String masterKeyAlias =
                    MasterKeys.getOrCreate(
                            MasterKeys.AES256_GCM_SPEC
                    );

            SharedPreferences securePrefs =
                    EncryptedSharedPreferences.create(
                            SECURE_PREFS_NAME,
                            masterKeyAlias,
                            context,
                            EncryptedSharedPreferences
                                    .PrefKeyEncryptionScheme
                                    .AES256_SIV,
                            EncryptedSharedPreferences
                                    .PrefValueEncryptionScheme
                                    .AES256_GCM
                    );

            token = securePrefs.getString(KEY_TOKEN, null);

        } catch (GeneralSecurityException | IOException e) {
            Log.e(
                    "FichierUtilitaire",
                    "Erreur critique : Impossible de lire "
                            + "le token : " + e.getMessage()
            );
        }

        return token;
    }

    /**
     * Supprime le token sécurisé stocké.
     *
     * @param context contexte Android
     */
    public static void effacerTokenSecurise(Context context) {
        try {
            String masterKeyAlias =
                    MasterKeys.getOrCreate(
                            MasterKeys.AES256_GCM_SPEC
                    );

            SharedPreferences securePrefs =
                    EncryptedSharedPreferences.create(
                            SECURE_PREFS_NAME,
                            masterKeyAlias,
                            context,
                            EncryptedSharedPreferences
                                    .PrefKeyEncryptionScheme
                                    .AES256_SIV,
                            EncryptedSharedPreferences
                                    .PrefValueEncryptionScheme
                                    .AES256_GCM
                    );

            securePrefs.edit()
                    .remove(KEY_TOKEN)
                    .apply();

            Log.d(
                    "FichierUtilitaire",
                    "Token supprimé."
            );

        } catch (GeneralSecurityException | IOException e) {
            Log.e(
                    "FichierUtilitaire",
                    "Erreur lors de la suppression du token."
            );
        }
    }
}