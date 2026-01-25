//package fr.dolorders.utilitaire;
//
//import android.content.Context;
//import android.util.Base64;
//
//import androidx.datastore.preferences.core.MutablePreferences;
//import androidx.datastore.preferences.core.Preferences;
//import androidx.datastore.preferences.core.PreferencesKeys;
//import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder;
//import androidx.datastore.rxjava3.RxDataStore;
//
//import com.google.crypto.tink.Aead;
//import com.google.crypto.tink.KeyTemplates;
//import com.google.crypto.tink.aead.AeadConfig;
//import com.google.crypto.tink.integration.android.AndroidKeysetManager;
//
//import java.nio.charset.StandardCharsets;
//
//import io.reactivex.rxjava3.core.Completable;
//import io.reactivex.rxjava3.core.Maybe;
//import io.reactivex.rxjava3.core.Single;
//
//public final class SecureTokenStore {
//
//    private static final String DATASTORE_NAME = "dolorders_secure_datastore";
//    private static final String KEYSET_NAME = "dolorders_tink_keyset";
//    private static final String PREF_FILE_NAME = "dolorders_tink_pref";
//
//    private static final Preferences.Key<String> KEY_TOKEN_ENC =
//            PreferencesKeys.stringKey("api_token_enc");
//
//    private static volatile SecureTokenStore instance;
//
//    private final RxDataStore<Preferences> dataStore;
//    private final Aead aead;
//
//    private SecureTokenStore(Context context) throws Exception {
//
//        Context appContext = context.getApplicationContext();
//
//        AeadConfig.register();
//
//        this.aead = new AndroidKeysetManager.Builder()
//                .withSharedPref(appContext, KEYSET_NAME, PREF_FILE_NAME)
//                .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
//                .withMasterKeyUri("android-keystore://dolorders_master_key")
//                .build()
//                .getKeysetHandle()
//                .getPrimitive(Aead.class);
//
//        this.dataStore = new RxPreferenceDataStoreBuilder(appContext, DATASTORE_NAME).build();
//    }
//
//    public static SecureTokenStore getInstance(Context context) {
//
//        if (instance == null) {
//            synchronized (SecureTokenStore.class) {
//                if (instance == null) {
//                    try {
//                        instance = new SecureTokenStore(context);
//                    } catch (Exception e) {
//                        throw new IllegalStateException("Impossible d'initialiser SecureTokenStore", e);
//                    }
//                }
//            }
//        }
//
//        return instance;
//    }
//
//    public Completable stockerTokenSecurise(String token) {
//
//        String tokenFinal = token;
//
//        if (tokenFinal == null) {
//            tokenFinal = "";
//        }
//
//        String encB64 = chiffrerBase64(tokenFinal);
//
//        return dataStore.updateDataAsync(prefsIn -> {
//            MutablePreferences prefsOut = prefsIn.toMutablePreferences();
//            prefsOut.set(KEY_TOKEN_ENC, encB64);
//            return Single.just(prefsOut);
//        }).ignoreElement();
//    }
//
//    public Maybe<String> lireTokenSecurise() {
//        return dataStore.data()
//                .firstOrError()
//                .flatMapMaybe(prefs -> {
//                    String encB64 = prefs.get(KEY_TOKEN_ENC);
//                    String token = dechiffrerBase64(encB64);
//
//                    if (token == null || token.isEmpty()) {
//                        return Maybe.empty();
//                    }
//
//                    return Maybe.just(token);
//                });
//    }
//
//    public Completable effacerTokenSecurise() {
//        return dataStore.updateDataAsync(prefsIn -> {
//            MutablePreferences prefsOut = prefsIn.toMutablePreferences();
//            prefsOut.remove(KEY_TOKEN_ENC);
//            return Single.just(prefsOut);
//        }).ignoreElement();
//    }
//
//    private String chiffrerBase64(String clair) {
//
//        String resultat = "";
//
//        try {
//            byte[] ciphertext = aead.encrypt(
//                    clair.getBytes(StandardCharsets.UTF_8),
//                    new byte[0]
//            );
//            resultat = Base64.encodeToString(ciphertext, Base64.NO_WRAP);
//        } catch (Exception e) {
//            resultat = "";
//        }
//
//        return resultat;
//    }
//
//    private String dechiffrerBase64(String encB64) {
//
//        String clair = null;
//
//        if (encB64 != null && !encB64.isEmpty()) {
//            try {
//                byte[] ciphertext = Base64.decode(encB64, Base64.NO_WRAP);
//                byte[] plaintext = aead.decrypt(ciphertext, new byte[0]);
//                clair = new String(plaintext, StandardCharsets.UTF_8);
//            } catch (Exception e) {
//                clair = null;
//            }
//        }
//
//        return clair;
//    }
//}