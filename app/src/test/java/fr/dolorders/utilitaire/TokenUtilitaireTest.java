///*
// * Pas de copyright ni de droit d'auteur           31/01/2026
// * TokenUtilitaireTest.java
// */
//package fr.dolorders.utilitaire;
//
//import static org.junit.Assert.assertEquals;
//import static org.junit.Assert.assertNull;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.anyString;
//import static org.mockito.ArgumentMatchers.eq;
//import static org.mockito.Mockito.verify;
//import static org.mockito.Mockito.when;
//
//import android.content.Context;
//import android.content.SharedPreferences;
//import android.util.Log;
//
//import androidx.security.crypto.EncryptedSharedPreferences;
//import androidx.security.crypto.MasterKeys;
//
//import org.junit.After;
//import org.junit.Before;
//import org.junit.Test;
//import org.mockito.Mock;
//import org.mockito.MockedStatic;
//import org.mockito.Mockito;
//import org.mockito.MockitoAnnotations;
//
//import java.io.IOException;
//import java.security.GeneralSecurityException;
//
///**
// * Tests unitaires purs (JVM) pour TokenUtilitaire.
// * Simule l'environnement de sécurité Android (MasterKeys, EncryptedSharedPreferences)
// * via des Mocks statiques pour valider la logique de stockage sans accéder au Keystore réel.
// */
//public class TokenUtilitaireTest {
//
//    private static final String KEY_TOKEN = "api_token";
//    private static final String DUMMY_TOKEN = "AZERTY123456";
//
//    @Mock
//    private Context context;
//
//    @Mock
//    private SharedPreferences sharedPrefs;
//
//    @Mock
//    private SharedPreferences.Editor editor;
//
//    // Mocks statiques pour les dépendances Android/Security
//    private MockedStatic<MasterKeys> mockedMasterKeys;
//    private MockedStatic<EncryptedSharedPreferences> mockedESP;
//    private MockedStatic<Log> mockedLog;
//
//    @Before
//    public void setUp() throws Exception {
//        MockitoAnnotations.openMocks(this);
//
//        // 1. Configuration du mock SharedPreferences (Comportement classique)
//        when(sharedPrefs.edit()).thenReturn(editor);
//        when(editor.putString(anyString(), anyString())).thenReturn(editor);
//        when(editor.remove(anyString())).thenReturn(editor);
//
//        // 2. Mocking de MasterKeys (pour éviter l'accès au Keystore)
//        mockedMasterKeys = Mockito.mockStatic(MasterKeys.class);
//        mockedMasterKeys.when(() -> MasterKeys.getOrCreate(any())).thenReturn("alias_mock");
//
//        // 3. Mocking de EncryptedSharedPreferences (pour retourner notre faux sharedPrefs)
//        mockedESP = Mockito.mockStatic(EncryptedSharedPreferences.class);
//        mockedESP.when(() -> EncryptedSharedPreferences.create(
//                anyString(),
//                anyString(),
//                any(Context.class),
//                any(EncryptedSharedPreferences.PrefKeyEncryptionScheme.class),
//                any(EncryptedSharedPreferences.PrefValueEncryptionScheme.class)
//        )).thenReturn(sharedPrefs);
//
//        // 4. Mocking de Log (pour éviter les erreurs "Method not mocked")
//        mockedLog = Mockito.mockStatic(Log.class);
//    }
//
//    @After
//    public void tearDown() {
//        // Fermeture obligatoire pour éviter les fuites de mémoire et conflits
//        if (mockedMasterKeys != null) mockedMasterKeys.close();
//        if (mockedESP != null) mockedESP.close();
//        if (mockedLog != null) mockedLog.close();
//    }
//
//    @Test
//    public void stockerTokenSecurise_EcritDansPreferences() {
//        TokenUtilitaire.stockerTokenSecurise(context, DUMMY_TOKEN);
//
//        // Vérifie qu'on a ouvert l'éditeur, mis la valeur et appliqué
//        verify(sharedPrefs).edit();
//        verify(editor).putString(KEY_TOKEN, DUMMY_TOKEN);
//        verify(editor).apply();
//    }
//
//    @Test
//    public void stockerTokenSecurise_GereExceptionSansCrasher() {
//        // Simulation d'une erreur critique de sécurité (ex: Keystore corrompu)
//        mockedMasterKeys.when(() -> MasterKeys.getOrCreate(any()))
//                .thenThrow(new GeneralSecurityException("Erreur Keystore"));
//
//        // L'appel ne doit pas lever d'exception (catch interne)
//        TokenUtilitaire.stockerTokenSecurise(context, DUMMY_TOKEN);
//
//        // Vérifie que l'erreur a été logguée
//        mockedLog.verify(() -> Log.e(eq("FichierService"), anyString()));
//    }
//
//    @Test
//    public void lireTokenSecurise_RetourneValeur_SiPresente() {
//        when(sharedPrefs.getString(KEY_TOKEN, null)).thenReturn(DUMMY_TOKEN);
//
//        String resultat = TokenUtilitaire.lireTokenSecurise(context);
//
//        assertEquals(DUMMY_TOKEN, resultat);
//    }
//
//    @Test
//    public void lireTokenSecurise_RetourneNull_SiAbsent() {
//        when(sharedPrefs.getString(KEY_TOKEN, null)).thenReturn(null);
//
//        String resultat = TokenUtilitaire.lireTokenSecurise(context);
//
//        assertNull(resultat);
//    }
//
//    @Test
//    public void lireTokenSecurise_RetourneNull_SiErreurTechnique() {
//        // Simulation erreur I/O
//        mockedMasterKeys.when(() -> MasterKeys.getOrCreate(any()))
//                .thenThrow(new IOException("Fichier corrompu"));
//
//        String resultat = TokenUtilitaire.lireTokenSecurise(context);
//
//        assertNull(resultat);
//        mockedLog.verify(() -> Log.e(eq("FichierService"), anyString()));
//    }
//
//    @Test
//    public void effacerTokenSecurise_SupprimeCle() {
//        TokenUtilitaire.effacerTokenSecurise(context);
//
//        verify(editor).remove(KEY_TOKEN);
//        verify(editor).apply();
//    }
//}