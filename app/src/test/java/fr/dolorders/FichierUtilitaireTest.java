/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * FichierUtilitaireTest.java
 */
package fr.dolorders;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;

import fr.dolorders.utilitaire.FichierUtilitaire;

/**
 * Classe de tests unitaires pour FichierUtilitaire.
 * Utilise Mockito pour simuler le contexte Android et les flux de fichiers.
 *
 * @author Valentin Munier-Génie
 */
public class FichierUtilitaireTest {

    @Mock
    private Context context;

    private File fichierTemporaire;

    /**
     * Initialisation des mocks avant chaque test.
     */
    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    /**
     * Nettoyage des ressources (fichiers temporaires) après chaque test.
     */
    @After
    public void tearDown() {
        if (fichierTemporaire != null && fichierTemporaire.exists()) {
            fichierTemporaire.delete();
        }
    }

    /**
     * Teste la lecture d'un fichier existant contenant une seule ligne.
     * Le contexte est configuré pour retourner un flux pointant vers un fichier réel temporaire.
     *
     * @throws IOException erreur technique I/O
     */
    @Test
    public void lireFichier_FichierExistant_RetourneContenu() throws IOException {
        // Préparation : Création d'un fichier réel sur le disque de test
        String contenuAttendu = "ContenuDeTest";
        fichierTemporaire = File.createTempFile("test_lecture", ".txt");

        try (FileWriter writer = new FileWriter(fichierTemporaire)) {
            writer.write(contenuAttendu);
        }

        // Simulation : Le contexte Android retourne un flux vers ce fichier
        FileInputStream fis = new FileInputStream(fichierTemporaire);
        when(context.openFileInput(anyString())).thenReturn(fis);

        // Exécution
        String resultat = FichierUtilitaire.lireFichier(context, "fichier.txt");

        // Vérification
        assertEquals(contenuAttendu, resultat);
    }

    /**
     * Teste la lecture d'un fichier contenant plusieurs lignes.
     * Note : L'implémentation actuelle concatène les lignes sans séparateur.
     *
     * @throws IOException erreur technique I/O
     */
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

        // "Ligne1" + "Ligne2" car le StringBuilder dans la méthode append(ligne) sans saut
        assertEquals("Ligne1Ligne2", resultat);
    }

    /**
     * Teste le cas où le fichier n'existe pas.
     * Une FileNotFoundException est levée par le contexte, la méthode doit retourner une chaîne vide.
     *
     * @throws IOException erreur technique I/O
     */
    @Test
    public void lireFichier_FichierInexistant_RetourneChaineVide() throws IOException {
        when(context.openFileInput(anyString())).thenThrow(new FileNotFoundException());

        String resultat = FichierUtilitaire.lireFichier(context, "inconnu.txt");

        assertEquals("", resultat);
    }

    /**
     * Teste l'écriture dans un fichier.
     * Vérifie que le flux est ouvert, que les octets sont écrits et que le flux est fermé.
     *
     * @throws IOException erreur technique I/O
     */
    @Test
    public void ecrireFichier_CasNominal_EcritDansFlux() throws IOException {
        String nomFichier = "sortie.txt";
        String contenu = "Données à sauvegarder";

        // Mock du flux de sortie
        FileOutputStream outputStreamMock = mock(FileOutputStream.class);
        when(context.openFileOutput(eq(nomFichier), anyInt())).thenReturn(outputStreamMock);

        // Exécution
        FichierUtilitaire.ecrireFichier(context, nomFichier, contenu);

        // Vérification que l'écriture a bien eu lieu sur le mock
        verify(outputStreamMock).write(contenu.getBytes());
        verify(outputStreamMock).close();
    }
}