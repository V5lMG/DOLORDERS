/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * ClientStockageTest.java
 */
package fr.dolorders.modele.stockage;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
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

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.FichierService;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Tests unitaires purs (JVM) pour ClientStockage.
 *
 * Utilise la réflexion pour injecter le Mock de FichierService à la place
 * de l'instance réelle créée dans le constructeur.
 */
public class ClientStockageTest {

    private static final String FICHIER_LOCAL = "local.json";
    private static final String FICHIER_IMPORTE = "importe.json";

    @Mock
    private Context context;

    @Mock
    private Client client;

    // Le mock qui remplace l'instance interne
    @Mock
    private FichierService fichierService;

    // Mock statique pour l'utilitaire JSON (reste statique)
    private MockedStatic<JsonUtilitaire> mockedJsonUtil;

    private ClientStockage stockage;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // 1. Prévention du crash lors du 'new FichierService(context)'
        when(context.getApplicationContext()).thenReturn(context);

        // 2. Instanciation
        stockage = new ClientStockage(context, FICHIER_LOCAL, FICHIER_IMPORTE);

        // 3. Injection du Mock FichierService via Réflexion
        injecterChampPrive("fichierService", fichierService);

        // 4. Mock statique JSON
        mockedJsonUtil = Mockito.mockStatic(JsonUtilitaire.class);
    }

    @After
    public void tearDown() {
        if (mockedJsonUtil != null) mockedJsonUtil.close();
    }

    @Test
    public void clientExisteDeja_RetourneVrai_SiPresentDansLocal() throws Exception {
        configurerClient("Dupont", "dupont@mail.com");

        simulerContenuFichier(FICHIER_LOCAL, creerJsonArrayAvecClient("Dupont", "dupont@mail.com"));
        simulerContenuFichier(FICHIER_IMPORTE, new JSONArray());

        boolean existe = stockage.clientExisteDeja(client);

        assertTrue("Le client devrait être détecté dans le fichier local", existe);
    }

    @Test
    public void clientExisteDeja_RetourneVrai_SiPresentDansImporte() throws Exception {
        configurerClient("Martin", "martin@mail.com");

        simulerContenuFichier(FICHIER_LOCAL, new JSONArray());
        simulerContenuFichier(FICHIER_IMPORTE, creerJsonArrayAvecClient("Martin", "martin@mail.com"));

        boolean existe = stockage.clientExisteDeja(client);

        assertTrue("Le client devrait être détecté dans le fichier importé", existe);
    }

    @Test
    public void clientExisteDeja_RetourneFaux_SiAbsentDeTout() throws Exception {
        configurerClient("Inconnu", "rien@mail.com");

        simulerContenuFichier(FICHIER_LOCAL, creerJsonArrayAvecClient("Autre", "autre@mail.com"));
        simulerContenuFichier(FICHIER_IMPORTE, new JSONArray());

        boolean existe = stockage.clientExisteDeja(client);

        assertFalse("Le client ne devrait pas exister", existe);
    }

    @Test
    public void clientExisteDeja_RetourneFaux_SiNomOkMaisMailDifferent() throws Exception {
        configurerClient("Dupont", "nouveau@mail.com");

        simulerContenuFichier(FICHIER_LOCAL, creerJsonArrayAvecClient("Dupont", "vieux@mail.com"));
        simulerContenuFichier(FICHIER_IMPORTE, new JSONArray());

        boolean existe = stockage.clientExisteDeja(client);

        assertFalse("Doit être faux car l'email diffère", existe);
    }

    @Test
    public void ajouterDansLocal_LitAjouteEtEcrit() throws Exception {
        configurerClient("Nouveau", "new@test.com");

        // Simulation : Le fichier local contient déjà 1 client
        JSONArray contenuActuel = creerJsonArrayAvecClient("Ancien", "old@test.com");
        simulerContenuFichier(FICHIER_LOCAL, contenuActuel);

        // Simulation conversion Client -> JSONObject
        JSONObject jsonClient = new JSONObject();
        jsonClient.put("nom_client", "Nouveau");
        mockedJsonUtil.when(() -> JsonUtilitaire.ObjetToJsonObject(client)).thenReturn(jsonClient);

        // Action
        stockage.ajouterDansLocal(client);

        // Vérification 1 : Lecture sur le Mock injecté
        verify(fichierService).lireFichier(FICHIER_LOCAL);

        // Vérification 2 : Écriture sur le Mock injecté
        // On vérifie que la méthode ecrireFichier est appelée avec le contenu mis à jour
        verify(fichierService).ecrireFichier(eq(FICHIER_LOCAL), eq(contenuActuel.toString()));

        // Vérification logique : le tableau manipulé a grandi (1 ancien + 1 nouveau = 2)
        assertTrue("Le tableau aurait dû passer à 2 éléments", contenuActuel.length() == 2);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void injecterChampPrive(String nomChamp, Object valeur) throws Exception {
        Field field = ClientStockage.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(stockage, valeur);
    }

    private void configurerClient(String nom, String mail) {
        when(client.getNom()).thenReturn(nom);
        when(client.getMail()).thenReturn(mail);
    }

    private void simulerContenuFichier(String nomFichier, JSONArray contenu) throws Exception {
        String jsonString = contenu.toString();

        // On configure le Mock d'Instance injecté
        when(fichierService.lireFichier(nomFichier)).thenReturn(jsonString);

        // On configure le Mock Statique pour la conversion inverse
        mockedJsonUtil.when(() -> JsonUtilitaire.ObjetToJsonArray(jsonString)).thenReturn(contenu);
    }

    private JSONArray creerJsonArrayAvecClient(String nom, String mail) throws Exception {
        JSONObject obj = new JSONObject();
        obj.put("nom_client", nom);
        obj.put("email", mail);

        JSONArray array = new JSONArray();
        array.put(obj);
        return array;
    }
}