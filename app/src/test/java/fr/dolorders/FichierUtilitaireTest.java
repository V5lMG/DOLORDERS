/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * FichierUtilitaireTest.java
 */
package fr.dolorders;

import static org.junit.Assert.assertEquals;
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
import org.mockito.MockitoAnnotations;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

import fr.dolorders.utilitaire.FichierUtilitaire;

/**
 * Classe de tests unitaires pour FichierUtilitaire.
 * Couvre les opérations de fichiers et les SharedPreferences standards.
 *
 * @author Valentin Munier-Génie
 */
public class FichierUtilitaireTest {

    @Mock
    private Context context;

    @Mock
    private SharedPreferences sharedPrefs;

    @Mock
    private SharedPreferences.Editor editor;

    private File fichierTemporaire;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Configuration par défaut des Mocks pour SharedPreferences
        // Quand on demande des préférences, on retourne notre objet mocké
        when(context.getSharedPreferences(anyString(), anyInt())).thenReturn(sharedPrefs);
        // Quand on demande l'éditeur, on retourne notre éditeur mocké
        when(sharedPrefs.edit()).thenReturn(editor);
        // Pour permettre le chaînage des appels (.putString(...).apply())
        when(editor.putString(anyString(), anyString())).thenReturn(editor);
        when(editor.putStringSet(anyString(), anySet())).thenReturn(editor);
        when(editor.remove(anyString())).thenReturn(editor);
    }

    @After
    public void tearDown() {
        if (fichierTemporaire != null && fichierTemporaire.exists()) {
            fichierTemporaire.delete();
        }
    }

    @Test
    public void lireFichier_FichierExistant_RetourneContenu() throws IOException {
        String contenuAttendu = "ContenuDeTest";
        fichierTemporaire = File.createTempFile("test_lecture", ".txt");

        try (FileWriter writer = new FileWriter(fichierTemporaire)) {
            writer.write(contenuAttendu);
        }

        FileInputStream fis = new FileInputStream(fichierTemporaire);
        when(context.openFileInput(anyString())).thenReturn(fis);

        String resultat = FichierUtilitaire.lireFichier(context, "fichier.txt");

        assertEquals(contenuAttendu, resultat);
    }

    @Test
    public void lireFichier_MultiLignes_ConcateneSansSautDeLigne() throws IOException {
        fichierTemporaire = File.createTempFile("test_multi", ".txt");
        try (FileWriter writer = new FileWriter(fichierTemporaire)) {
            writer.write("Ligne1\n");
            writer.write("Ligne2");
        }

        FileInputStream fis = new FileInputStream(fichierTemporaire);
        when(context.openFileInput(anyString())).thenReturn(fis);

        String resultat = FichierUtilitaire.lireFichier(context, "fichier.txt");

        assertEquals("Ligne1Ligne2", resultat);
    }

    @Test
    public void lireFichier_FichierInexistant_RetourneChaineVide() throws IOException {
        when(context.openFileInput(anyString())).thenThrow(new FileNotFoundException());
        String resultat = FichierUtilitaire.lireFichier(context, "inconnu.txt");
        assertEquals("", resultat);
    }

    @Test
    public void ecrireFichier_CasNominal_EcritDansFlux() throws IOException {
        String nomFichier = "sortie.txt";
        String contenu = "Données à sauvegarder";

        FileOutputStream outputStreamMock = mock(FileOutputStream.class);
        when(context.openFileOutput(eq(nomFichier), anyInt())).thenReturn(outputStreamMock);

        FichierUtilitaire.ecrireFichier(context, nomFichier, contenu);

        verify(outputStreamMock).write(contenu.getBytes());
        verify(outputStreamMock).close();
    }

    @Test
    public void sauvegarderUrlEtHistorique_NouvelleUrl_SauvegardeEtAjouteHistorique() {
        String url = "https://mon-dolibarr.fr";
        // On simule un historique vide au départ
        when(sharedPrefs.getStringSet(anyString(), any())).thenReturn(new HashSet<>());

        // Exécution
        FichierUtilitaire.sauvegarderUrlEtHistorique(context, url);

        // Vérifications
        // 1. Vérifie qu'on sauvegarde l'URL courante
        verify(editor).putString("current_url", url);

        // 2. Vérifie qu'on met à jour la liste (Set)
        // On utilise un ArgumentCaptor pour capturer ce qui a été passé à la méthode
        ArgumentCaptor<Set<String>> setCaptor = ArgumentCaptor.forClass(Set.class);
        verify(editor).putStringSet(eq("url_list"), setCaptor.capture());

        Set<String> valeurCapturee = setCaptor.getValue();
        assertTrue("L'historique doit contenir la nouvelle URL", valeurCapturee.contains(url));
        verify(editor).apply(); // Vérifie qu'on valide les changements
    }

    @Test
    public void getUrlCourante_RetourneValeurStockee() {
        String urlAttendue = "https://test.com";
        when(sharedPrefs.getString("current_url", null)).thenReturn(urlAttendue);

        String resultat = FichierUtilitaire.getUrlCourante(context);

        assertEquals(urlAttendue, resultat);
    }

    @Test
    public void getHistoriqueUrls_HistoriqueExistant_RetourneSetDesUrls() {
        // Préparation (Arrange)
        Set<String> jeuDeDonnees = new HashSet<>();
        jeuDeDonnees.add("https://url1.com");
        jeuDeDonnees.add("https://url2.com");

        // On dit au mock : quand on demande la clé "url_list", renvoie mon jeu de données
        // Le matcher 'any()' sert à accepter le HashSet vide par défaut passé en 2ème argument
        when(sharedPrefs.getStringSet(eq("url_list"), any())).thenReturn(jeuDeDonnees);

        // Exécution (Act)
        Set<String> resultat = FichierUtilitaire.getHistoriqueUrls(context);

        // Vérification (Assert)
        assertEquals(2, resultat.size());
        assertTrue(resultat.contains("https://url1.com"));
        assertTrue(resultat.contains("https://url2.com"));
    }

    @Test
    public void getHistoriqueUrls_HistoriqueVide_RetourneSetVide() {
        // Préparation : on simule un retour vide (comme si c'était la première ouverture de l'app)
        when(sharedPrefs.getStringSet(eq("url_list"), any())).thenReturn(new HashSet<>());

        // Exécution
        Set<String> resultat = FichierUtilitaire.getHistoriqueUrls(context);

        // Vérification
        assertTrue("Le set retourné devrait être vide", resultat.isEmpty());
    }

    @Test
    public void sauvegarderIdentite_SauvegardeNomEtPrenom() {
        String nom = "Dupont";
        String prenom = "Jean";

        FichierUtilitaire.sauvegarderIdentite(context, nom, prenom);

        verify(editor).putString("user_nom", nom);
        verify(editor).putString("user_prenom", prenom);
        verify(editor).apply();
    }

    @Test
    public void getNom_RetourneNomStocke() {
        when(sharedPrefs.getString("user_nom", "")).thenReturn("Compostel");

        String resultat = FichierUtilitaire.getNom(context);

        assertEquals("Compostel", resultat);
    }

    @Test
    public void getPrenom_RetourneNomStocke() {
        when(sharedPrefs.getString("user_prenom", "")).thenReturn("Martin");

        String resultat = FichierUtilitaire.getPrenom(context);

        assertEquals("Martin", resultat);
    }

    @Test
    public void effacerIdentite_SupprimeLesCles() {
        FichierUtilitaire.effacerIdentite(context);

        verify(editor).remove("user_nom");
        verify(editor).remove("user_prenom");
        verify(editor).apply();
    }
}