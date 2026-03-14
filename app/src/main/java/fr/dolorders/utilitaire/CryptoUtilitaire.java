/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * CryptoUtilitaire.java
 */
package fr.dolorders.utilitaire;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Utilitaire de chiffrement AES-GCM utilisant le Keystore Android.
 *
 * @author Valentin Munier-Génie
 */
public class CryptoUtilitaire {

    /** Nom du fournisseur de stockage de cles Android. */
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";

    /** Identifiant unique de la cle cryptographique dans le Keystore. */
    private static final String ALIAS_CLE = "DolOrdersSecKey";

    /** Algorithme de chiffrement utilise (AES GCM sans remplissage). */
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    /**
     * Chiffre une chaine de caracteres.
     *
     * @param dataEnClair Texte a chiffrer
     * @return Chaine formattee "IV:CONTENU_CHIFFRE" ou null
     */
    public static String chiffrer(String dataEnClair) {
        String resultat = null;
        try {
            SecretKey secretKey = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] iv = cipher.getIV();
            byte[] rawData = dataEnClair.getBytes(StandardCharsets.UTF_8);
            byte[] encryption = cipher.doFinal(rawData);

            String ivStr = Base64.encodeToString(iv, Base64.DEFAULT).trim();
            String contentStr = Base64.encodeToString(encryption,
                    Base64.DEFAULT).trim();

            resultat = ivStr + ":" + contentStr;
        } catch (Exception e) {
            Log.e("CryptoUtilitaire", "Erreur chiffrement : " + e.getMessage());
        }
        return resultat;
    }

    /**
     * Dechiffre une chaine precedemment chiffree par cette classe.
     *
     * @param dataChiffree Chaine formattee "IV:CONTENU_CHIFFRE"
     * @return Texte en clair ou null
     */
    public static String dechiffrer(String dataChiffree) {
        String resultat = null;
        boolean estValide = dataChiffree != null && dataChiffree.contains(":");

        if (estValide) {
            try {
                String[] parts = dataChiffree.split(":");
                byte[] iv = Base64.decode(parts[0], Base64.DEFAULT);
                byte[] encryptedData = Base64.decode(parts[1], Base64.DEFAULT);

                SecretKey secretKey = getSecretKey();
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                GCMParameterSpec spec = new GCMParameterSpec(128, iv);
                cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

                byte[] decodedData = cipher.doFinal(encryptedData);
                resultat = new String(decodedData, StandardCharsets.UTF_8);
            } catch (Exception e) {
                Log.e("CryptoUtilitaire", "Erreur déchiffrement : "
                        + e.getMessage());
            }
        }
        return resultat;
    }

    /**
     * Recupere ou genere la cle secrete dans le Hardware Keystore.
     *
     * @return La cle secrete AES
     * @throws Exception Si l'acces au Keystore echoue
     */
    private static SecretKey getSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
        keyStore.load(null);
        SecretKey key;

        if (!keyStore.containsAlias(ALIAS_CLE)) {
            String algoAes = KeyProperties.KEY_ALGORITHM_AES;
            KeyGenerator kg = KeyGenerator.getInstance(algoAes,
                    ANDROID_KEY_STORE);

            int purposes = KeyProperties.PURPOSE_ENCRYPT
                    | KeyProperties.PURPOSE_DECRYPT;

            kg.init(new KeyGenParameterSpec.Builder(ALIAS_CLE, purposes)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(
                            KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build());
            key = kg.generateKey();
        } else {
            KeyStore.Entry entry = keyStore.getEntry(ALIAS_CLE, null);
            key = ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }

        return key;
    }
}