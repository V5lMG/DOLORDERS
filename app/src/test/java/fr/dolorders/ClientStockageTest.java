/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ClientStockageTest.java
 */
package fr.dolorders;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;


import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.io.IOException;

import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.entite.Client;
import fr.dolorders.utilitaire.FichierUtilitaire;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Classe de tests unitaires pour le service ClientStockage.
 * Utilise Mockito pour isoler le test des accès fichiers et
 * des conversions JSON statiques.
 *
 * @author Valentin Munier-Génie
 */
public class ClientStockageTest {

    private static final String FICHIER_LOCAL = "local.json";
    private static final String FICHIER_IMPORTE = "importe.json";

    @Mock
    private Context context;

    private ClientStockage clientStockage;
    private MockedStatic<FichierUtilitaire> fichierUtilitaireMock;
    private MockedStatic<JsonUtilitaire> jsonUtilitaireMock;

    /**
     * Initialisation des mocks et de l'instance à tester.
     * Les méthodes statiques utilitaires sont interceptées ici.
     */
    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Initialisation des mocks statiques
        fichierUtilitaireMock = mockStatic(FichierUtilitaire.class);
        jsonUtilitaireMock = mockStatic(JsonUtilitaire.class);

        clientStockage = new ClientStockage(context, FICHIER_LOCAL, FICHIER_IMPORTE);
    }

    /**
     * Nettoyage des mocks statiques après chaque test pour éviter les fuites de mémoire.
     */
    @After
    public void tearDown() {
        fichierUtilitaireMock.close();
        jsonUtilitaireMock.close();
    }

    /**
     * Vérifie que clientExisteDeja retourne false si les fichiers sont vides.
     *
     * @throws Exception en cas d'erreur technique
     */
    @Test
    public void clientExisteDeja_AucunClient_RetourneFaux() throws Exception {
        mockLectureFichier(FICHIER_LOCAL, "[]");
        mockLectureFichier(FICHIER_IMPORTE, "[]");

        // Simule la conversion String -> JSONArray vide
        mockConversionJsonArray("[]", new JSONArray());

        Client client = creerClient("Dupont", "test@test.fr");

        boolean resultat = clientStockage.clientExisteDeja(client);

        assertFalse(resultat);
    }

    /**
     * Vérifie la détection d'un doublon présent dans le fichier local.
     *
     * @throws Exception en cas d'erreur technique
     */
    @Test
    public void clientExisteDeja_PresentLocal_RetourneVrai() throws Exception {
        // Le fichier local contient le client
        String jsonLocal = "[{'nom_client':'Dupont', 'email':'test@test.fr'}]";
        mockLectureFichier(FICHIER_LOCAL, jsonLocal);
        mockLectureFichier(FICHIER_IMPORTE, "[]");

        // Simule la conversion JSON
        JSONArray tableauLocal = new JSONArray();
        JSONObject obj = new JSONObject();
        obj.put("nom_client", "Dupont");
        obj.put("email", "test@test.fr");
        tableauLocal.put(obj);

        mockConversionJsonArray(jsonLocal, tableauLocal);
        mockConversionJsonArray("[]", new JSONArray());

        Client client = creerClient("Dupont", "test@test.fr");

        boolean resultat = clientStockage.clientExisteDeja(client);

        assertTrue(resultat);
    }

    /**
     * Vérifie la détection d'un doublon présent dans le fichier importé.
     *
     * @throws Exception en cas d'erreur technique
     */
    @Test
    public void clientExisteDeja_PresentImporte_RetourneVrai() throws Exception {
        mockLectureFichier(FICHIER_LOCAL, "[]");
        String jsonImporte = "[{'nom_client':'Martin', 'email':'martin@test.fr'}]";
        mockLectureFichier(FICHIER_IMPORTE, jsonImporte);

        // Configuration des conversions JSON
        mockConversionJsonArray("[]", new JSONArray());

        JSONArray tableauImporte = new JSONArray();
        JSONObject obj = new JSONObject();
        obj.put("nom_client", "Martin");
        obj.put("email", "martin@test.fr");
        tableauImporte.put(obj);
        mockConversionJsonArray(jsonImporte, tableauImporte);

        Client client = creerClient("Martin", "martin@test.fr");

        boolean resultat = clientStockage.clientExisteDeja(client);

        assertTrue(resultat);
    }

    /**
     * Vérifie qu'un client avec le même nom mais un mail différent n'est pas un doublon.
     *
     * @throws Exception en cas d'erreur technique
     */
    @Test
    public void clientExisteDeja_MemeNomMailDifferent_RetourneFaux() throws Exception {
        String jsonLocal = "[{'nom_client':'Dupont', 'email':'vieux@test.fr'}]";
        mockLectureFichier(FICHIER_LOCAL, jsonLocal);
        mockLectureFichier(FICHIER_IMPORTE, "[]");

        JSONArray tableauLocal = new JSONArray();
        JSONObject obj = new JSONObject();
        obj.put("nom_client", "Dupont");
        obj.put("email", "vieux@test.fr");
        tableauLocal.put(obj);

        mockConversionJsonArray(jsonLocal, tableauLocal);
        mockConversionJsonArray("[]", new JSONArray());

        // Client avec mail différent
        Client client = creerClient("Dupont", "nouveau@test.fr");

        boolean resultat = clientStockage.clientExisteDeja(client);

        assertFalse(resultat);
    }

    /**
     * Vérifie l'ajout d'un client dans le fichier local.
     * Doit lire le fichier existant, ajouter le JSON, et écrire le résultat.
     *
     * @throws Exception en cas d'erreur technique
     */
    @Test
    public void ajouterDansLocal_EcritureCorrecte() throws Exception {
        // État initial : fichier vide
        mockLectureFichier(FICHIER_LOCAL, "[]");
        JSONArray tableauVide = new JSONArray();
        mockConversionJsonArray("[]", tableauVide);

        Client client = creerClient("Nouveau", "new@test.fr");

        // Simule la conversion Client -> JSONObject
        JSONObject clientJson = new JSONObject();
        clientJson.put("nom_client", "Nouveau");
        jsonUtilitaireMock.when(() -> JsonUtilitaire.ObjetToJsonObject(client))
                .thenReturn(clientJson);

        clientStockage.ajouterDansLocal(client);

        fichierUtilitaireMock.verify(() -> FichierUtilitaire.ecrireFichier(
                eq(context),
                eq(FICHIER_LOCAL),
                anyString()
        ));
    }

    /**
     * Utilitaire pour mocker la lecture de fichier via FichierUtilitaire.
     *
     * @param nomFichier nom du fichier attendu
     * @param contenuRetourne contenu JSON simulé
     */
    private void mockLectureFichier(String nomFichier, String contenuRetourne) throws IOException {
        fichierUtilitaireMock.when(() -> FichierUtilitaire.lireFichier(context, nomFichier))
                .thenReturn(contenuRetourne);
    }

    /**
     * Utilitaire pour mocker la conversion String vers JSONArray via JsonUtilitaire.
     *
     * @param jsonString chaîne en entrée
     * @param tableauRetourne objet JSONArray en sortie
     */
    private void mockConversionJsonArray(String jsonString, JSONArray tableauRetourne) throws JSONException {
        jsonUtilitaireMock.when(() -> JsonUtilitaire.ObjetToJsonArray(jsonString))
                .thenReturn(tableauRetourne);
    }

    /**
     * Crée un client simple pour les tests.
     *
     * @param nom nom du client
     * @param mail email du client
     * @return instance de Client
     */
    private Client creerClient(String nom, String mail) {
        Client c = new Client();
        c.setNom(nom);
        c.setMail(mail);
        return c;
    }
}