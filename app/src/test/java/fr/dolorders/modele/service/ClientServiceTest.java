/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * ClientServiceTest.java
 */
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
 * Verifie la logique metier et la communication avec le stockage local.
 */
public class ClientServiceTest {

    @Mock
    private Context context;

    @Mock
    private ClientStockage clientStockage;

    @Mock
    private Client client;

    private ClientService clientService;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        clientService = new ClientService(context);

        // Injection du mock de stockage dans le service via reflexion
        Field field = ClientService.class.getDeclaredField("clientStockage");
        field.setAccessible(true);
        field.set(clientService, clientStockage);

        configurerClientValide();
    }

    /**
     * Verifie que l'enregistrement echoue si le nom du client est vide.
     * Verifie egalement qu'aucune action de stockage n'est declenchee.
     */
    @Test
    public void traiterEnregistrement_Erreur_SiNomVide() throws Exception {
        // Preparation : client avec un nom vide
        when(client.getNom()).thenReturn("");

        // Execution du traitement
        String resultat = clientService.traiterEnregistrementClient(client);

        // Verification du code d'erreur attendu
        assertEquals(ClientService.RETOUR_NOM_OBLIGATOIRE, resultat);

        // Verification : le service ne doit jamais tenter d'ecrire dans le stockage
        verify(clientStockage, never()).ajouterDansLocal(any());
        verify(clientStockage, never()).modifierDansLocal(any());
    }

    /**
     * Test de la validation du format du code postal.
     */
    @Test
    public void traiterEnregistrement_Erreur_SiCodePostalInvalide() {
        when(client.getCodePostal()).thenReturn("12");

        String resultat = clientService.traiterEnregistrementClient(client);

        assertEquals(ClientService.RETOUR_CP_FORMAT, resultat);
    }

    /**
     * Test du scenario nominal de creation d'un client.
     */
    @Test
    public void traiterEnregistrement_Succes_Creation() throws Exception {
        when(client.getMajEnCours()).thenReturn(0);
        when(clientStockage.clientExisteDeja(client)).thenReturn(false);

        String resultat = clientService.traiterEnregistrementClient(client);

        assertEquals(ClientService.RETOUR_OK, resultat);
        verify(clientStockage).ajouterDansLocal(client);
        verify(client).setTmsSaisie(any());
    }

    /**
     * Test du scenario nominal de modification d'un client.
     */
    @Test
    public void traiterEnregistrement_Succes_Modification() throws Exception {
        when(client.getMajEnCours()).thenReturn(1);

        String resultat = clientService.traiterEnregistrementClient(client);

        assertEquals(ClientService.RETOUR_OK, resultat);
        verify(clientStockage).modifierDansLocal(client);
        verify(client).setTmsModifiee(any());
        verify(client).setMajEffectue(1);
    }

    /**
     * Test de la suppression d'un client.
     */
    @Test
    public void supprimerClient_AppelStockage() throws Exception {
        when(client.getId()).thenReturn("ID_TEST_99");

        boolean succes = clientService.supprimerClient(client);

        assertTrue(succes);
        verify(clientStockage).supprimerDansLocal("ID_TEST_99");
    }

    /**
     * Test de la gestion des doublons a la creation.
     */
    @Test
    public void traiterEnregistrement_Erreur_SiDoublon() throws Exception {
        when(client.getMajEnCours()).thenReturn(0);
        when(clientStockage.clientExisteDeja(client)).thenReturn(true);

        String resultat = clientService.traiterEnregistrementClient(client);

        assertEquals(ClientService.RETOUR_CLIENT_EXISTE, resultat);
        verify(clientStockage, never()).ajouterDansLocal(any());
    }

    /**
     * Verifie que la recuperation retourne la liste complete fournie par le stockage.
     */
    @Test
    public void recupererTousLesClientsLocaux_Nominal_RetourneListe() throws Exception {
        // Preparation : creation d'une liste de test
        List<Client> listeAttendue = new java.util.ArrayList<>();
        listeAttendue.add(client);

        // Simulation : le stockage retourne la liste
        when(clientStockage.recupererListeComplete()).thenReturn(listeAttendue);

        // Execution du service
        List<Client> resultat = clientService.recupererTousLesClientsLocaux();

        // Verifications
        assertEquals(1, resultat.size());
        assertEquals(client, resultat.get(0));
        verify(clientStockage).recupererListeComplete();
    }

    /**
     * Verifie qu'en cas d'erreur technique, le service retourne une liste vide.
     * Empeche la propagation des exceptions IOException ou JSONException.
     */
    @Test
    public void recupererTousLesClientsLocaux_Erreur_RetourneListeVide() throws Exception {
        // Simulation : le stockage leve une exception
        when(clientStockage.recupererListeComplete()).thenThrow(new IOException("Lecture impossible"));

        // Execution du service
        List<Client> resultat = clientService.recupererTousLesClientsLocaux();

        // Verifications
        assertTrue(resultat.isEmpty());
        assertEquals(0, resultat.size());
    }

    /**
     * Configure un mock client avec des donnees valides pour eviter
     * de repeter les when() dans chaque test.
     */
    private void configurerClientValide() {
        when(client.getNom()).thenReturn("IUT Rodez");
        when(client.getAdresse()).thenReturn("50 Avenue de Bordeaux");
        when(client.getVille()).thenReturn("Rodez");
        when(client.getCodePostal()).thenReturn("12000");
        when(client.validerTelephone()).thenReturn(null);
        when(client.validerEmail()).thenReturn(null);
        when(client.getMajEnCours()).thenReturn(0);
    }
}