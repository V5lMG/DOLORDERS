/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * FichierServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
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
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

import fr.dolorders.utilitaire.CryptoUtilitaire;

/**
 * Tests unitaires pour FichierService (Version Instanciable).
 * Couvre :
 * - I/O Fichiers (Lecture/Ecriture)
 * - SharedPreferences (URL, Identité)
 * - Token Sécurisé (via Mock de CryptoUtilitaire)
 */
public class FichierServiceTest {

    @Mock
    private Context context;

    @Mock
    private SharedPreferences sharedPrefs;

    @Mock
    private SharedPreferences.Editor editor;

    private MockedStatic<CryptoUtilitaire> mockedCrypto;
    private FichierService service;
    private File fichierTemporaire;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // 1. IMPORTANT : Mock du getApplicationContext() appelé dans le constructeur
        when(context.getApplicationContext()).thenReturn(context);

        // 2. Configuration SharedPreferences
        when(context.getSharedPreferences(anyString(), anyInt())).thenReturn(sharedPrefs);
        when(sharedPrefs.edit()).thenReturn(editor);
        // Fluent API mocks
        when(editor.putString(anyString(), anyString())).thenReturn(editor);
        when(editor.putStringSet(anyString(), anySet())).thenReturn(editor);
        when(editor.remove(anyString())).thenReturn(editor);

        // 3. Mock statique pour la cryptographie (Token)
        mockedCrypto = Mockito.mockStatic(CryptoUtilitaire.class);

        // 4. Instanciation du service à tester
        service = new FichierService(context);
    }

    @After
    public void tearDown() {
        if (fichierTemporaire != null && fichierTemporaire.exists()) {
            fichierTemporaire.delete();
        }
        // Fermeture du mock statique obligatoire
        if (mockedCrypto != null) {
            mockedCrypto.close();
        }
    }

    // -------------------------------------------------------------------------
    // Tests Fichiers (Raw)
    // -------------------------------------------------------------------------

    @Test
    public void lireFichier_FichierExistant_RetourneContenu() throws IOException {
        String contenuAttendu = "ContenuDeTest";
        fichierTemporaire = File.createTempFile("test_lecture", ".txt");

        try (FileWriter writer = new FileWriter(fichierTemporaire)) {
            writer.write(contenuAttendu);
        }

        FileInputStream fis = new FileInputStream(fichierTemporaire);
        when(context.openFileInput(anyString())).thenReturn(fis);

        // Appel sur l'instance 'service'
        String resultat = service.lireFichier("fichier.txt");

        assertEquals(contenuAttendu, resultat);
    }

    @Test
    public void lireFichier_FichierInexistant_RetourneChaineVide() throws IOException {
        when(context.openFileInput(anyString())).thenThrow(new FileNotFoundException());

        String resultat = service.lireFichier("inconnu.txt");

        assertEquals("", resultat);
    }

    @Test
    public void ecrireFichier_CasNominal_EcritDansFlux() throws IOException {
        String nomFichier = "sortie.txt";
        String contenu = "Données à sauvegarder";

        FileOutputStream outputStreamMock = mock(FileOutputStream.class);
        when(context.openFileOutput(eq(nomFichier), anyInt())).thenReturn(outputStreamMock);

        service.ecrireFichier(nomFichier, contenu);

        verify(outputStreamMock).write(contenu.getBytes());
        verify(outputStreamMock).close();
    }

    // -------------------------------------------------------------------------
    // Tests Préférences : URL & Historique
    // -------------------------------------------------------------------------

    @Test
    public void sauvegarderUrlEtHistorique_NouvelleUrl_SauvegardeEtAjouteHistorique() {
        String url = "https://mon-dolibarr.fr";
        when(sharedPrefs.getStringSet(anyString(), any())).thenReturn(new HashSet<>());

        service.sauvegarderUrlEtHistorique(url);

        verify(editor).putString("current_url", url);
        ArgumentCaptor<Set<String>> setCaptor = ArgumentCaptor.forClass(Set.class);
        verify(editor).putStringSet(eq("url_list"), setCaptor.capture());

        assertTrue(setCaptor.getValue().contains(url));
        verify(editor).apply();
    }

    @Test
    public void getUrlCourante_RetourneValeurStockee() {
        when(sharedPrefs.getString("current_url", null)).thenReturn("https://test.com");
        assertEquals("https://test.com", service.getUrlCourante());
    }

    @Test
    public void getHistoriqueUrls_RetourneSet() {
        Set<String> dataset = new HashSet<>();
        dataset.add("A");
        when(sharedPrefs.getStringSet(eq("url_list"), any())).thenReturn(dataset);

        Set<String> result = service.getHistoriqueUrls();
        assertEquals(1, result.size());
        assertTrue(result.contains("A"));
    }

    // -------------------------------------------------------------------------
    // Tests Préférences : Identité
    // -------------------------------------------------------------------------

    @Test
    public void sauvegarderIdentite_SauvegardeNomEtPrenom() {
        service.sauvegarderIdentite("Dupont", "Jean");

        verify(editor).putString("user_nom", "Dupont");
        verify(editor).putString("user_prenom", "Jean");
        verify(editor).apply();
    }

    @Test
    public void effacerIdentite_SupprimeLesCles() {
        service.effacerIdentite();

        verify(editor).remove("user_nom");
        verify(editor).remove("user_prenom");
        verify(editor).apply();
    }

    // -------------------------------------------------------------------------
    // Tests Préférences : Token Sécurisé (Nouveau)
    // -------------------------------------------------------------------------

    @Test
    public void sauvegarderToken_ChiffreEtEnregistre() {
        String tokenClair = "SECRET123";
        String tokenChiffre = "CRYPTED_DATA";

        // Simulation du comportement de CryptoUtilitaire
        mockedCrypto.when(() -> CryptoUtilitaire.chiffrer(tokenClair)).thenReturn(tokenChiffre);

        service.sauvegarderToken(tokenClair);

        // Vérification que le service a chiffré AVANT de stocker
        mockedCrypto.verify(() -> CryptoUtilitaire.chiffrer(tokenClair));
        verify(editor).putString("api_token_enc", tokenChiffre);
        verify(editor).apply();
    }

    @Test
    public void getToken_LitEtDechiffre() {
        String tokenChiffre = "CRYPTED_DATA";
        String tokenClair = "SECRET123";

        // Simulation : SharedPreferences retourne la version chiffrée
        when(sharedPrefs.getString("api_token_enc", null)).thenReturn(tokenChiffre);

        // Simulation : CryptoUtilitaire déchiffre
        mockedCrypto.when(() -> CryptoUtilitaire.dechiffrer(tokenChiffre)).thenReturn(tokenClair);

        String resultat = service.getToken();

        assertEquals(tokenClair, resultat);
    }

    @Test
    public void getToken_RetourneNull_SiPasDeTokenEnBase() {
        when(sharedPrefs.getString("api_token_enc", null)).thenReturn(null);
        assertNull(service.getToken());
    }

    @Test
    public void effacerToken_SupprimeCle() {
        service.effacerToken();
        verify(editor).remove("api_token_enc");
        verify(editor).apply();
    }
}