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
 * Permet de chiffrer des données manuellement avant stockage.
 *
 * @author Valentin Munier-Génie
 */
public class CryptoUtilitaire {

    /**
     * Nom du fournisseur de stockage de clés Android.
     * Utilise "AndroidKeyStore" pour garantir que les clés sont stockées
     * dans le matériel sécurisé (TEE/StrongBox) et non accessibles par l'OS.
     */
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";

    /**
     * Identifiant unique de la clé cryptographique dans le Keystore.
     */
    private static final String ALIAS_CLE = "DolOrdersSecKey";

    /**
     * Algorithme de chiffrement utilisé.
     * - AES : Advanced Encryption Standard (Robuste).
     * - GCM : Galois/Counter Mode (Assure la confidentialité ET l'intégrité).
     * - NoPadding : Pas de remplissage requis pour le mode GCM.
     */
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    /**
     * Chiffre une chaîne de caractères.
     * Le résultat contient l'IV (vecteur d'initialisation) et le message chiffré,
     * séparés par deux points, le tout encodé en Base64.
     */
    public static String chiffrer(String dataEnClair) {
        try {
            SecretKey secretKey = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] iv = cipher.getIV();
            byte[] encryption = cipher.doFinal(dataEnClair.getBytes(StandardCharsets.UTF_8));

            String ivString = Base64.encodeToString(iv, Base64.DEFAULT).trim();
            String contentString = Base64.encodeToString(encryption, Base64.DEFAULT).trim();

            // On stocke "IV:CONTENU_CHIFFRE" pour pouvoir déchiffrer plus tard
            return ivString + ":" + contentString;

        } catch (Exception e) {
            Log.e("CryptoUtilitaire", "Erreur chiffrement : " + e.getMessage());
            return null;
        }
    }

    /**
     * Déchiffre une chaîne précédemment chiffrée par cette classe.
     */
    public static String dechiffrer(String dataChiffree) {
        if (dataChiffree == null || !dataChiffree.contains(":")) return null;

        try {
            String[] parts = dataChiffree.split(":");
            byte[] iv = Base64.decode(parts[0], Base64.DEFAULT);
            byte[] encryptedData = Base64.decode(parts[1], Base64.DEFAULT);

            SecretKey secretKey = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(128, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

            byte[] decodedData = cipher.doFinal(encryptedData);
            return new String(decodedData, StandardCharsets.UTF_8);

        } catch (Exception e) {
            Log.e("CryptoUtilitaire", "Erreur déchiffrement : " + e.getMessage());
            return null;
        }
    }

    /**
     * Récupère ou génère la clé secrète dans le Hardware Keystore.
     */
    private static SecretKey getSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
        keyStore.load(null);

        if (!keyStore.containsAlias(ALIAS_CLE)) {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);
            keyGenerator.init(
                    new KeyGenParameterSpec.Builder(ALIAS_CLE,
                            KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                            .build());
            return keyGenerator.generateKey();
        } else {
            return ((KeyStore.SecretKeyEntry) keyStore.getEntry(ALIAS_CLE, null)).getSecretKey();
        }
    }
}