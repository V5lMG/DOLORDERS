/*
 * Pas de copyright ni de droit d'auteur           01/02/2026
 * PreferenceServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

import fr.dolorders.utilitaire.CryptoUtilitaire;

/**
 * Tests unitaires pour PreferenceService.
 * Verifie la persistance des fichiers, des preferences et la securite des tokens.
 */
public class PreferenceServiceTest {

    @Mock
    private Context context;

    @Mock
    private SharedPreferences sharedPrefs;

    @Mock
    private SharedPreferences.Editor editor;

    private MockedStatic<CryptoUtilitaire> mockedCrypto;
    private PreferenceService service;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Simulation du contexte et des preferences
        when(context.getApplicationContext()).thenReturn(context);
        when(context.getSharedPreferences(anyString(), anyInt())).thenReturn(sharedPrefs);

        // Configuration de l'editeur fluide (Pattern Builder)
        when(sharedPrefs.edit()).thenReturn(editor);
        when(editor.putString(anyString(), anyString())).thenReturn(editor);
        when(editor.putStringSet(anyString(), any())).thenReturn(editor);
        when(editor.remove(anyString())).thenReturn(editor);

        // Mock statique pour le chiffrement
        mockedCrypto = Mockito.mockStatic(CryptoUtilitaire.class);

        service = new PreferenceService(context);
    }

    @After
    public void tearDown() {
        if (mockedCrypto != null) {
            mockedCrypto.close();
        }
    }

    @Test
    public void lireFichier_CasNominal_RetourneTexte() throws IOException {
        File tempFile = File.createTempFile("test_unit", ".txt");
        String contenuAttendu = "Ligne1Ligne2";

        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            fos.write("Ligne1\nLigne2".getBytes());
        }

        FileInputStream fis = new FileInputStream(tempFile);
        when(context.openFileInput("test.txt")).thenReturn(fis);

        assertEquals(contenuAttendu, service.lireFichier("test.txt"));
        tempFile.delete();
    }

//    @Test
//    public void sauvegarderIdentite_EnregistreNomEtPrenom() {
//        service.sauvegarderIdentite("Thierry", "Erwan");
//
//        verify(editor).putString("user_nom", "Thierry");
//        verify(editor).putString("user_prenom", "Erwan");
//        verify(editor).apply();
//    }

    @Test
    public void effacerIdentite_SupprimeCles() {
        service.effacerIdentite();

        verify(editor).remove("user_nom");
        verify(editor).remove("user_prenom");
        verify(editor).apply();
    }

    @Test
    public void sauvegarderToken_ChiffreEtStocke() {
        String clair = "token123";
        String crypte = "ABCDEF";

        mockedCrypto.when(() -> CryptoUtilitaire.chiffrer(clair)).thenReturn(crypte);

        service.sauvegarderToken(clair);

        verify(editor).putString("api_token_enc", crypte);
        verify(editor).apply();
    }

    @Test
    public void getToken_DechiffreValeurStockee() {
        String crypte = "ABCDEF";
        String clair = "token123";

        when(sharedPrefs.getString("api_token_enc", null)).thenReturn(crypte);
        mockedCrypto.when(() -> CryptoUtilitaire.dechiffrer(crypte)).thenReturn(clair);

        assertEquals(clair, service.getToken());
    }

    @Test
    public void effacerToken_SupprimeCleUnique() {
        service.effacerToken();

        verify(editor).remove("api_token_enc");
        verify(editor).apply();
    }

    @Test
    @SuppressWarnings("unchecked")
    public void sauvegarderUrlEtHistorique_AjouteDansLeSet() {
        String url = "https://dolibarr.fr";
        when(sharedPrefs.getStringSet(eq("url_list"), any())).thenReturn(new HashSet<>());

        service.sauvegarderUrlEtHistorique(url);

        verify(editor).putString("current_url", url);
        ArgumentCaptor<Set<String>> captor = ArgumentCaptor.forClass(Set.class);
        verify(editor).putStringSet(eq("url_list"), captor.capture());

        assertTrue(captor.getValue().contains(url));
    }
}