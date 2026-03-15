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

import java.util.List;

import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.service.PreferenceService;
import fr.dolorders.utilitaire.JsonUtilitaire;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CommandeStockageTest {

    private Context mockContext;
    private PreferenceService mockPreferenceService;
    private MockedConstruction<PreferenceService> preferenceServiceMockedConstruction;
    private MockedStatic<JsonUtilitaire> jsonUtilitaireMockedStatic;

    private CommandeStockage commandeStockage;
    private final String FICHIER_LOCAL = "commandes_locales.json";

    @Before
    public void setUp() {
        mockContext = mock(Context.class);

        // Intercepter la création de PreferenceService pour pouvoir le mocker sans vrai contexte Android
        preferenceServiceMockedConstruction = Mockito.mockConstruction(PreferenceService.class,
                (mock, context) -> {
                    mockPreferenceService = mock;
                });

        // Simuler les méthodes statiques de JsonUtilitaire
        jsonUtilitaireMockedStatic = Mockito.mockStatic(JsonUtilitaire.class);

        commandeStockage = new CommandeStockage(mockContext, FICHIER_LOCAL);
    }

    @After
    public void tearDown() {
        // Toujours fermer les mocks statiques et constructeurs pour libérer la mémoire entre les tests
        preferenceServiceMockedConstruction.close();
        jsonUtilitaireMockedStatic.close();
    }

    @Test
    public void testAjouterCommandeLocal() throws Exception {
        Commande commande = creerCommandeTest("cmd_1", "Dupont", 150.0);

        JSONObject jsonMock = new JSONObject();
        jsonMock.put("id_local", "cmd_1");
        jsonMock.put("nom_client", "Dupont");

        // Simuler un fichier local vide au départ
        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("");
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonObject(commande))
                .thenReturn(jsonMock);

        commandeStockage.ajouterCommandeLocal(commande);

        // Vérifier l'écriture avec suppression des espaces pour éviter les erreurs liées au .toString(4)
        verify(mockPreferenceService).ecrireFichier(eq(FICHIER_LOCAL), Mockito.argThat(
                json -> {
                    String jsonPropre = json.replaceAll("\\s+", "");
                    return jsonPropre.contains("\"id_local\":\"cmd_1\"") && jsonPropre.contains("\"nom_client\":\"Dupont\"");
                }
        ));
    }

    @Test
    public void testModifierCommandeLocal() throws Exception {
        // On modifie la commande cmd_1 pour changer le nom du client et le prix
        Commande cmdModifiee = creerCommandeTest("cmd_1", "Dupont Modifié", 200.0);

        JSONArray arrayLocal = new JSONArray();

        // Commande 1 existante (avant modif)
        JSONObject ancienneCmd1 = new JSONObject();
        ancienneCmd1.put("id_local", "cmd_1");
        ancienneCmd1.put("nom_client", "Ancien Nom");
        ancienneCmd1.put("total_ttc", 150.0);

        // Commande 2 (qui ne doit pas être impactée)
        JSONObject cmd2 = new JSONObject();
        cmd2.put("id_local", "cmd_2");
        cmd2.put("nom_client", "Martin");
        cmd2.put("total_ttc", 80.0);

        arrayLocal.put(ancienneCmd1);
        arrayLocal.put(cmd2);

        // Ce que donnera la conversion de la commande 1 modifiée
        JSONObject nouvelleCmd1Mock = new JSONObject();
        nouvelleCmd1Mock.put("id_local", "cmd_1");
        nouvelleCmd1Mock.put("nom_client", "Dupont Modifié");
        nouvelleCmd1Mock.put("total_ttc", 200.0);

        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("dummy");
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonArray("dummy")).thenReturn(arrayLocal);
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonObject(cmdModifiee)).thenReturn(nouvelleCmd1Mock);

        commandeStockage.modifierCommandeLocal(cmdModifiee);

        verify(mockPreferenceService).ecrireFichier(eq(FICHIER_LOCAL), Mockito.argThat(
                json -> {
                    String jsonPropre = json.replaceAll("\\s+", "");
                    // On vérifie que le nouveau nom a écrasé l'ancien, et que la cmd_2 est intacte
                    return jsonPropre.contains("\"nom_client\":\"DupontModifié\"")
                            && jsonPropre.contains("\"id_local\":\"cmd_2\"");
                }
        ));
    }

    @Test
    public void testRecupererToutesLesCommandes_FichierVide() throws Exception {
        // Teste si le fichier contient juste des espaces, ou est vide (trim().isEmpty() == true)
        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("   ");

        List<Commande> liste = commandeStockage.recupererToutesLesCommandes();

        assertTrue("La liste devrait être vide", liste.isEmpty());
    }

    @Test
    public void testRecupererToutesLesCommandes_AvecDonnees() throws Exception {
        JSONArray arrayLocal = new JSONArray();
        JSONObject cmdJson1 = new JSONObject();
        cmdJson1.put("id_local", "cmd_1");
        arrayLocal.put(cmdJson1);

        Commande commandeMock = creerCommandeTest("cmd_1", "Client A", 100.0);

        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("dummy");
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonArray("dummy")).thenReturn(arrayLocal);

        // Simuler la conversion Json vers l'Objet Commande
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.JsonObjectToObjet(eq(cmdJson1), eq(Commande.class)))
                .thenReturn(commandeMock);

        List<Commande> liste = commandeStockage.recupererToutesLesCommandes();

        assertEquals("La liste devrait contenir 1 élément", 1, liste.size());
        assertEquals("L'ID local de la commande devrait correspondre", "cmd_1", liste.get(0).getIdLocal());
        assertEquals("Le nom du client devrait être 'Client A'", "Client A", liste.get(0).getNomClient());
    }

    @Test
    public void testSupprimerDansLocal() throws Exception {
        JSONArray arrayLocal = new JSONArray();

        JSONObject cmdJson1 = new JSONObject();
        cmdJson1.put("id_local", "cmd_1");

        JSONObject cmdJson2 = new JSONObject();
        cmdJson2.put("id_local", "cmd_2");

        arrayLocal.put(cmdJson1);
        arrayLocal.put(cmdJson2);

        when(mockPreferenceService.lireFichier(FICHIER_LOCAL)).thenReturn("dummy");
        jsonUtilitaireMockedStatic.when(() -> JsonUtilitaire.ObjetToJsonArray("dummy")).thenReturn(arrayLocal);

        // On supprime cmd_1
        commandeStockage.supprimerDansLocal("cmd_1");

        // On s'attend à ce que le fichier soit réécrit UNIQUEMENT avec cmd_2
        verify(mockPreferenceService).ecrireFichier(eq(FICHIER_LOCAL), Mockito.argThat(
                json -> {
                    String jsonPropre = json.replaceAll("\\s+", "");
                    return jsonPropre.contains("\"id_local\":\"cmd_2\"") && !jsonPropre.contains("\"id_local\":\"cmd_1\"");
                }
        ));
    }

    /**
     * Méthode utilitaire pour générer rapidement une Commande en fonction de la vraie classe.
     */
    private Commande creerCommandeTest(String idLocal, String nomClient, double totalTtc) {
        Commande cmd = new Commande();
        cmd.setIdLocal(idLocal);
        cmd.setNomClient(nomClient);
        cmd.setTotalTTC(totalTtc);
        return cmd;
    }
}