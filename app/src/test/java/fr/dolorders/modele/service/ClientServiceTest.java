package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.json.JSONException;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.stockage.ClientStockage;

/**
 * Tests unitaires mis à jour pour ClientService.
 * Prend en compte la gestion des erreurs par tableaux (String[]).
 */
public class ClientServiceTest {

    @Mock
    private Context context;

    @Mock
    private ClientStockage clientStockage;

    @Mock
    private HeaderUiService headerUiService;

    @Mock
    private Client client;

    private ClientService clientService;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        clientService = new ClientService(context);

        // Injection des mocks via réflexion
        injecterMock("clientStockage", clientStockage);
        injecterMock("headerService", headerUiService);

        configurerComportementParDefaut();
    }

    private void injecterMock(String nomChamp, Object mock) throws Exception {
        Field field = ClientService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(clientService, mock);
    }

    private void configurerComportementParDefaut() {
        when(client.getNom()).thenReturn("IUT Rodez");
        when(client.getAdresse()).thenReturn("50 Avenue de Bordeaux");
        when(client.getVille()).thenReturn("Rodez");
        when(client.getCodePostal()).thenReturn("12000");
        when(client.validerTelephone()).thenReturn(null);
        when(client.validerEmail()).thenReturn(null);
        when(client.getMajEnCours()).thenReturn(0);

        when(headerUiService.buildNomUtilisateur()).thenReturn("Erwan Thierry");
    }

    @Test
    public void traiterEnregistrement_Succes_Creation() throws Exception {
        when(client.getMajEnCours()).thenReturn(0);
        when(clientStockage.clientExisteDeja(client)).thenReturn(false);

        String[] resultats = clientService.traiterEnregistrementClient(client);

        // Succès = tableau de taille 0
        assertEquals(0, resultats.length);
        verify(clientStockage).ajouterDansLocal(client);
    }

    @Test
    public void traiterEnregistrement_Succes_Modification() throws Exception {
        when(client.getMajEnCours()).thenReturn(1);
        when(client.getId()).thenReturn("ID_MODIF");

        String[] resultats = clientService.traiterEnregistrementClient(client);

        assertEquals(0, resultats.length);
        verify(clientStockage).supprimerDansLocal("ID_MODIF");
        verify(clientStockage).modifierDansLocal(client);
    }

    @Test
    public void traiterEnregistrement_Erreur_ValidationMultiple() throws JSONException, IOException {
        // Simule plusieurs erreurs simultanées
        when(client.getNom()).thenReturn("");
        when(client.getCodePostal()).thenReturn("ABC"); // Format incorrect

        String[] resultats = clientService.traiterEnregistrementClient(client);

        // On vérifie que le service renvoie bien les deux erreurs
        assertEquals(2, resultats.length);
        assertEquals(ClientService.RETOUR_NOM_OBLIGATOIRE, resultats[0]);
        assertEquals(ClientService.RETOUR_CP_FORMAT, resultats[1]);

        verify(clientStockage, never()).ajouterDansLocal(any());
    }

    @Test
    public void traiterEnregistrement_Erreur_SiDoublon() throws Exception {
        when(clientStockage.clientExisteDeja(client)).thenReturn(true);

        String[] resultats = clientService.traiterEnregistrementClient(client);

        assertEquals(1, resultats.length);
        assertEquals(ClientService.RETOUR_CLIENT_EXISTE, resultats[0]);
    }

    @Test
    public void traiterEnregistrement_Erreur_Technique() throws Exception {
        when(clientStockage.clientExisteDeja(client)).thenThrow(new IOException());

        String[] resultats = clientService.traiterEnregistrementClient(client);

        assertEquals(1, resultats.length);
        assertEquals(ClientService.RETOUR_ERREUR_TECHNIQUE, resultats[0]);
    }

    @Test
    public void supprimerClient_AppelStockageOk() throws Exception {
        when(client.getId()).thenReturn("ID_99");

        boolean succes = clientService.supprimerClient(client);

        assertTrue(succes);
        verify(clientStockage).supprimerDansLocal("ID_99");
    }

    @Test
    public void recupererTousLesClientsLocaux_Erreur_RetourneListeVide() throws Exception {
        when(clientStockage.recupererListeComplete()).thenThrow(new IOException());

        List<Client> resultat = clientService.recupererTousLesClientsLocaux();

        assertTrue(resultat.isEmpty());
    }
}