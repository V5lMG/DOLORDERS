package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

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
 * Tests unitaires pour ClientService.
 * Vérifie la logique métier, la validation et l'interaction avec le stockage et l'UI.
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

        // Injection des mocks via réflexion pour isoler le test de l'environnement Android
        injecterMock("clientStockage", clientStockage);
        injecterMock("headerService", headerUiService);

        configurerComportementParDefaut();
    }

    /**
     * Utilitaire pour injecter des dépendances privées.
     */
    private void injecterMock(String nomChamp, Object mock) throws Exception {
        Field field = ClientService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(clientService, mock);
    }

    /**
     * Prépare les retours par défaut des mocks.
     */
    private void configurerComportementParDefaut() {
        // Données client valides
        when(client.getNom()).thenReturn("IUT Rodez");
        when(client.getAdresse()).thenReturn("50 Avenue de Bordeaux");
        when(client.getVille()).thenReturn("Rodez");
        when(client.getCodePostal()).thenReturn("12000");
        when(client.validerTelephone()).thenReturn(null);
        when(client.validerEmail()).thenReturn(null);
        when(client.getMajEnCours()).thenReturn(0);

        // Utilisateur par défaut
        when(headerUiService.buildNomUtilisateur()).thenReturn("Erwan Thierry");
    }

    @Test
    public void traiterEnregistrement_Succes_Creation() throws Exception {
        when(client.getMajEnCours()).thenReturn(0);
        when(clientStockage.clientExisteDeja(client)).thenReturn(false);

        String resultat = clientService.traiterEnregistrementClient(client);

        // Vérifications
        assertEquals(ClientService.RETOUR_OK, resultat);
        verify(client).setFkUserSaisie("Erwan Thierry"); // Vérifie que l'auteur est bien positionné
        verify(client).setTmsSaisie(any()); // Vérifie l'horodatage
        verify(clientStockage).ajouterDansLocal(client);
    }

    @Test
    public void traiterEnregistrement_Succes_Modification() throws Exception {
        // Un client en modification possède déjà un ID et majEnCours = 1
        when(client.getMajEnCours()).thenReturn(1);
        when(client.getId()).thenReturn("ID_CLIENT_123");

        String resultat = clientService.traiterEnregistrementClient(client);

        assertEquals(ClientService.RETOUR_OK, resultat);
        verify(clientStockage).supprimerDansLocal("ID_CLIENT_123"); // Nettoyage avant ré-écriture
        verify(clientStockage).modifierDansLocal(client);
        verify(client).setTmsModifiee(any());
        verify(client).setMajEnCours(0); // Vérifie que l'état de modification est réinitialisé
    }

    @Test
    public void traiterEnregistrement_Erreur_SiNomVide() throws Exception {
        when(client.getNom()).thenReturn("");

        String resultat = clientService.traiterEnregistrementClient(client);

        assertEquals(ClientService.RETOUR_NOM_OBLIGATOIRE, resultat);
        verify(clientStockage, never()).ajouterDansLocal(any());
    }

    @Test
    public void traiterEnregistrement_Erreur_SiCodePostalMalFormate() {
        when(client.getCodePostal()).thenReturn("12A34"); // Format incorrect

        String resultat = clientService.traiterEnregistrementClient(client);

        assertEquals(ClientService.RETOUR_CP_FORMAT, resultat);
    }

    @Test
    public void traiterEnregistrement_Erreur_SiDoublon() throws Exception {
        when(client.getMajEnCours()).thenReturn(0);
        when(clientStockage.clientExisteDeja(client)).thenReturn(true);

        String resultat = clientService.traiterEnregistrementClient(client);

        assertEquals(ClientService.RETOUR_CLIENT_EXISTE, resultat);
        verify(clientStockage, never()).ajouterDansLocal(any());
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
        // Simule une erreur de lecture fichier
        when(clientStockage.recupererListeComplete()).thenThrow(new IOException());

        List<Client> resultat = clientService.recupererTousLesClientsLocaux();

        assertTrue(resultat.isEmpty());
    }
}