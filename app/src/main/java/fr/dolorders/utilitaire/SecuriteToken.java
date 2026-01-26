package fr.dolorders.utilitaire;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.IOException;
import java.security.GeneralSecurityException;

public final class SecuriteToken {

    private static final String SECURE_PREFS_NAME = "SecureTokens";

    // Clés de stockage
    private static final String KEY_TOKEN = "api_token";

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
