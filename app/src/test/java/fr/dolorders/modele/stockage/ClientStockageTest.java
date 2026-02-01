/*
 * Pas de copyright ni de droit d'auteur           01/02/2026
 * ClientStockageTest.java
 */
package fr.dolorders.modele.stockage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.FichierService;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Tests unitaires pour ClientStockage.
 * Verifie la manipulation des fichiers JSON et la logique de recherche.
 */
public class ClientStockageTest {

    private static final String FICHIER_L = "local.json";
    private static final String FICHIER_I = "importe.json";

    @Mock
    private Context context;

    @Mock
    private FichierService fichierService;

    @Mock
    private Client client;

    private ClientStockage stockage;
    private MockedStatic<JsonUtilitaire> mockedJson;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // Mock context pour le constructeur
        when(context.getApplicationContext()).thenReturn(context);

        stockage = new ClientStockage(context, FICHIER_L, FICHIER_I);

        // Injection du mock FichierService par reflexion
        injecterFichierService();

        mockedJson = Mockito.mockStatic(JsonUtilitaire.class);
    }

    /**
     * Injecte le mock fichierService dans l'instance de stockage.
     */
    private void injecterFichierService() throws Exception {
        Field field = ClientStockage.class.getDeclaredField("fichierService");
        field.setAccessible(true);
        field.set(stockage, fichierService);
    }

    @After
    public void tearDown() {
        if (mockedJson != null) {
            mockedJson.close();
        }
    }

    @Test
    public void clientExisteDeja_RetourneVrai_SiPresent() throws Exception {
        configurerClientMock("Dupont", "dupont@test.com");

        JSONArray localArray = creerTableauAvecClient("Dupont", "dupont@test.com", "1");
        simulerFichier(FICHIER_L, localArray);
        simulerFichier(FICHIER_I, new JSONArray());

        boolean resultat = stockage.clientExisteDeja(client);

        assertTrue(resultat);
    }

    @Test
    public void clientExisteDeja_RetourneFaux_SiMailDifferent() throws Exception {
        configurerClientMock("Dupont", "nouveau@test.com");

        JSONArray localArray = creerTableauAvecClient("Dupont", "vieux@test.com", "1");
        simulerFichier(FICHIER_L, localArray);
        simulerFichier(FICHIER_I, new JSONArray());

        boolean resultat = stockage.clientExisteDeja(client);

        assertFalse(resultat);
    }

    @Test
    public void ajouterDansLocal_MetAJourLeFichier() throws Exception {
        configurerClientMock("Martin", "martin@test.com");
        simulerFichier(FICHIER_L, new JSONArray());

        JSONObject nouveauJson = new JSONObject();
        nouveauJson.put("nom_client", "Martin");
        mockedJson.when(() -> JsonUtilitaire.ObjetToJsonObject(client)).thenReturn(nouveauJson);

        stockage.ajouterDansLocal(client);

        verify(fichierService).ecrireFichier(eq(FICHIER_L), contains("Martin"));
    }

    @Test
    public void supprimerDansLocal_AppelEcriture() throws Exception {
        JSONArray liste = new JSONArray();
        liste.put(creerJsonClient("1", "ClientA", "a@a.com"));
        liste.put(creerJsonClient("2", "ClientB", "b@b.com"));
        simulerFichier(FICHIER_L, liste);

        stockage.supprimerDansLocal("1");

        // On verifie que le fichier est reecrit sans le client 1
        verify(fichierService).ecrireFichier(eq(FICHIER_L), contains("\"id\": \"2\""));
    }

    @Test
    public void modifierDansLocal_RemplaceClient() throws Exception {
        when(client.getId()).thenReturn("1");

        JSONArray liste = new JSONArray();
        liste.put(creerJsonClient("1", "Ancien", "a@a.com"));
        simulerFichier(FICHIER_L, liste);

        JSONObject nouveauJson = creerJsonClient("1", "Nouveau", "a@a.com");
        mockedJson.when(() -> JsonUtilitaire.ObjetToJsonObject(client)).thenReturn(nouveauJson);

        stockage.modifierDansLocal(client);

        verify(fichierService).ecrireFichier(eq(FICHIER_L), contains("Nouveau"));
    }

    @Test
    public void recupererListeComplete_RetourneObjets() throws Exception {
        JSONArray liste = new JSONArray();
        liste.put(creerJsonClient("1", "Test", "t@t.com"));
        simulerFichier(FICHIER_L, liste);

        mockedJson.when(() -> JsonUtilitaire.JsonObjectToObjet(any(JSONObject.class), eq(Client.class)))
                .thenReturn(client);

        List<Client> result = stockage.recupererListeComplete();

        assertEquals(1, result.size());
        assertEquals(client, result.get(0));
    }

    private void configurerClientMock(String nom, String mail) {
        when(client.getNom()).thenReturn(nom);
        when(client.getMail()).thenReturn(mail);
    }

    private void simulerFichier(String nom, JSONArray array) throws Exception {
        String contenu = array.toString();
        when(fichierService.lireFichier(nom)).thenReturn(contenu);
        mockedJson.when(() -> JsonUtilitaire.ObjetToJsonArray(contenu)).thenReturn(array);
    }

    private JSONObject creerJsonClient(String id, String nom, String mail) throws Exception {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("nom_client", nom);
        obj.put("email", mail);
        return obj;
    }

    private JSONArray creerTableauAvecClient(String nom, String mail, String id) throws Exception {
        JSONArray array = new JSONArray();
        array.put(creerJsonClient(id, nom, mail));
        return array;
    }
}