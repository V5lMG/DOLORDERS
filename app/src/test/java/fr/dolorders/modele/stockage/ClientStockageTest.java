package fr.dolorders.modele.stockage;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.Arrays;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.PreferenceService;
import fr.dolorders.utilitaire.JsonUtilitaire;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ClientStockageTest {

    private Context mockContext;
    private PreferenceService mockPreferenceService;
    private MockedConstruction<PreferenceService> preferenceServiceMockedConstruction;
    private MockedStatic<JsonUtilitaire> jsonUtilitaireMockedStatic;

    private ClientStockage clientStockage;
    private final String FICHIER_LOCAL = "clients_locaux.json";
    private final String FICHIER_IMPORTE = "clients_importes.json";

    @Before
    public void setUp() {
        mockContext = mock(Context.class);

        // Intercepter la création de PreferenceService dans le constructeur
        preferenceServiceMockedConstruction = Mockito.mockConstruction(PreferenceService.class,
                (mock, context) -> {
                    mockPreferenceService = mock;
                });

        // Simuler les méthodes statiques de JsonUtilitaire
        jsonUtilitaireMockedStatic = Mockito.mockStatic(JsonUtilitaire.class);

        clientStockage = new ClientStockage(mockContext, FICHIER_LOCAL, FICHIER_IMPORTE);
    }

    @After
    public void tearDown() {
        // Fermer les mocks statiques et constructeurs pour éviter les fuites de mémoire
        preferenceServiceMockedConstruction.close();
        jsonUtilitaireMockedStatic.close();
    }

    @Test
    public void testClientExisteDeja_PresentEnLocal() throws Exception {
        Client client = creerClientTest("1", "Dupont", "mail@test.com");

        // Simuler le contenu du fichier local
        JSONArray arrayLocal = new JSONArray();
        JSONObject clientJson = new JSONObject();
        clientJson.put("nom_client", "Dupont");
        clientJson.put("adresse", "1 rue Test");
        clientJson.put("ville", "Paris");
        clientJson.put("cp", "75000");
        clientJson.put("tel", "0102030405");
        clientJson.put("email", "mail@test.com");
        arrayLocal.put(clientJson);

        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("dummy_local");
        when(mockPreferenceService.lireFichier(FICHIER_IMPORTE)).thenReturn(""); // Fichier vide

        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonArray("dummy_local"))
                .thenReturn(arrayLocal);

        boolean existe = clientStockage.clientExisteDeja(client);

        assertTrue("Le client devrait être détecté comme existant", existe);
    }

    @Test
    public void testClientExisteDeja_NonPresent() throws Exception {
        Client client = creerClientTest("1", "Inconnu", "inconnu@test.com");

        when(mockPreferenceService.lireFichier(anyString())).thenReturn(""); // Fichiers vides

        boolean existe = clientStockage.clientExisteDeja(client);

        assertFalse("Le client ne devrait pas exister", existe);
    }

    @Test
    public void testAjouterDansLocal() throws Exception {
        Client client = creerClientTest("2", "Martin", "martin@test.com");
        JSONObject jsonObjectMock = new JSONObject();
        jsonObjectMock.put("id", "2");

        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn(""); // Fichier initialement vide
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonObject(client))
                .thenReturn(jsonObjectMock);

        clientStockage.ajouterDansLocal(client);

        // Vérifier que ecrireFichier a été appelé avec le bon nom de fichier
        verify(mockPreferenceService).ecrireFichier(eq(FICHIER_LOCAL), anyString());
    }

    @Test
    public void testSupprimerDansLocal() throws Exception {
        JSONArray arrayLocal = new JSONArray();
        JSONObject clientJson1 = new JSONObject();
        clientJson1.put("id", "1");
        JSONObject clientJson2 = new JSONObject();
        clientJson2.put("id", "2");
        arrayLocal.put(clientJson1);
        arrayLocal.put(clientJson2);

        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("dummy");
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonArray("dummy"))
                .thenReturn(arrayLocal);

        clientStockage.supprimerDansLocal("1");

        // L'écriture devrait se faire avec un tableau contenant uniquement l'ID 2
        // On supprime les espaces générés par le toString(4) pour fiabiliser le test
        verify(mockPreferenceService).ecrireFichier(eq(FICHIER_LOCAL), Mockito.argThat(
                json -> {
                    String jsonPropre = json.replaceAll("\\s+", "");
                    return jsonPropre.contains("\"id\":\"2\"") && !jsonPropre.contains("\"id\":\"1\"");
                }
        ));
    }

    @Test
    public void testModifierDansLocal_ClientExistant() throws Exception {
        Client modifie = creerClientTest("1", "Nouveau Nom", "nouveau@mail.com");

        JSONArray arrayLocal = new JSONArray();
        JSONObject ancienJson = new JSONObject();
        ancienJson.put("id", "1");
        ancienJson.put("nom", "Ancien Nom");
        arrayLocal.put(ancienJson);

        JSONObject nouveauJsonMock = new JSONObject();
        nouveauJsonMock.put("id", "1");
        nouveauJsonMock.put("nom", "Nouveau Nom");

        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("dummy");
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonArray("dummy")).thenReturn(arrayLocal);
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonObject(modifie)).thenReturn(nouveauJsonMock);

        clientStockage.modifierDansLocal(modifie);

        verify(mockPreferenceService).ecrireFichier(eq(FICHIER_LOCAL), Mockito.argThat(
                json -> json.contains("Nouveau Nom")
        ));
    }

    @Test
    public void testRecupererListeComplete_FichierVide() throws Exception {
        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("  "); // Teste les espaces blancs

        List<Client> liste = clientStockage.recupererListeComplete();

        assertTrue("La liste devrait être vide", liste.isEmpty());
    }

    @Test
    public void testSauvegarderClientsImportes() throws Exception {
        Client clientDejaLocal = creerClientTest("1", "Local", "local@test.com");
        Client clientNouveau = creerClientTest("2", "Nouveau", "nouveau@test.com");

        List<Client> importes = Arrays.asList(clientDejaLocal, clientNouveau);

        // Simuler le fichier local contenant déjà l'ID 1
        JSONArray locaux = new JSONArray();
        JSONObject jsonLocal = new JSONObject();
        jsonLocal.put("id", "1");
        locaux.put(jsonLocal);

        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("dummy_local");
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonArray("dummy_local")).thenReturn(locaux);

        JSONObject jsonNouveauMock = new JSONObject();
        jsonNouveauMock.put("id", "2");
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonObject(clientNouveau)).thenReturn(jsonNouveauMock);

        clientStockage.sauvegarderClientsImportes(importes);

        // Vérifier que seul le client 2 (nouveau) a été sauvegardé dans FICHIER_IMPORTE
        verify(mockPreferenceService).ecrireFichier(eq(FICHIER_IMPORTE), Mockito.argThat(
                json -> {
                    String jsonPropre = json.replaceAll("\\s+", "");
                    return jsonPropre.contains("\"id\":\"2\"") && !jsonPropre.contains("\"id\":\"1\"");
                }
        ));
    }

    /**
     * Méthode utilitaire pour créer un client de test rapidement.
     */
    private Client creerClientTest(String id, String nom, String mail) {
        Client client = new Client();
        // Remplacer par vos vrais setters (supposés ici)
        client.setId(id);
        client.setNom(nom);
        client.setAdresse("1 rue Test");
        client.setVille("Paris");
        client.setCodePostal("75000");
        client.setTelephone("0102030405");
        client.setMail(mail);
        return client;
    }
}