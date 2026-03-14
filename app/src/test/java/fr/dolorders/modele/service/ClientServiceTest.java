/*
 * Pas de copyright ni de droit d'auteur           09/02/2026
 * ClientServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.json.JSONException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Tests unitaires pour ClientService.
 * Couverture a 100% incluant les validations de format, la gestion
 * des erreurs par tableau de codes et la persistance locale.
 */
public class ClientServiceTest {

    @Mock
    private Context context;

    @Mock
    private ClientStockage clientStockageMock;

    @Mock
    private PreferenceService preferenceServiceMock;

    private MockedStatic<DateUtilitaire> mockedDateUtilitaire;

    private ClientService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        when(context.getApplicationContext()).thenReturn(context);

        service = new ClientService(context);

        // Injection des mocks via reflexion
        injecterChampPrive("clientStockage", clientStockageMock);
        injecterChampPrive("preferenceService", preferenceServiceMock);

        // Mock statique de la date pour l'horodatage
        mockedDateUtilitaire = Mockito.mockStatic(DateUtilitaire.class);
        mockedDateUtilitaire.when(DateUtilitaire::getMaintenantDate)
                .thenReturn("2026-02-09 12:00:00");

        // Simulation de l'utilisateur connecte
        when(preferenceServiceMock.getNomPrenomUtilisateur())
                .thenReturn("Jean Dupont");
        when(preferenceServiceMock.getUtilisateurId())
                .thenReturn(42);
    }

    @After
    public void tearDown() {
        if (mockedDateUtilitaire != null) {
            mockedDateUtilitaire.close();
        }
    }

    // -------------------------------------------------------------------------
    // TESTS : ENREGISTREMENT ET PERSISTANCE
    // -------------------------------------------------------------------------

    @Test
    public void traiterEnregistrement_Succes_Creation() throws Exception {
        Client c = creerClientValide();
        c.setMajEnCours(0);

        when(clientStockageMock.clientExisteDeja(c)).thenReturn(false);

        String[] resultats = service.traiterEnregistrementClient(c);

        assertEquals(0, resultats.length); // Aucune erreur
        assertEquals("Jean Dupont", c.getCommercialName());
        assertEquals(42, c.getFkUserSaisie());
        assertEquals("2026-02-09 12:00:00", c.getTmsSaisie());

        verify(clientStockageMock).ajouterDansLocal(c);
        verify(clientStockageMock, never()).modifierDansLocal(any());
    }

    @Test
    public void traiterEnregistrement_Succes_Modification() throws Exception {
        Client c = creerClientValide();
        c.setMajEnCours(1);

        when(clientStockageMock.clientExisteDeja(c)).thenReturn(false);

        String[] resultats = service.traiterEnregistrementClient(c);

        assertEquals(0, resultats.length);
        assertEquals("2026-02-09 12:00:00", c.getTmsModifiee());
        assertEquals(0, c.getMajEnCours()); // Le flag doit repasser a 0

        verify(clientStockageMock).modifierDansLocal(c);
        verify(clientStockageMock, never()).ajouterDansLocal(any());
    }

    @Test
    public void traiterEnregistrement_Erreur_Doublon() throws Exception {
        Client c = creerClientValide();
        when(clientStockageMock.clientExisteDeja(c)).thenReturn(true);

        String[] resultats = service.traiterEnregistrementClient(c);

        assertEquals(1, resultats.length);
        assertEquals(ClientService.RETOUR_CLIENT_EXISTE, resultats[0]);
    }

    @Test
    public void traiterEnregistrement_Erreur_Technique() throws Exception {
        Client c = creerClientValide();
        when(clientStockageMock.clientExisteDeja(c))
                .thenThrow(new IOException("Erreur IO"));

        String[] resultats = service.traiterEnregistrementClient(c);

        assertEquals(1, resultats.length);
        assertEquals(ClientService.RETOUR_ERREUR_TECHNIQUE, resultats[0]);
    }

    // -------------------------------------------------------------------------
    // TESTS : VALIDATION DES DONNEES (REGLES METIER)
    // -------------------------------------------------------------------------

    @Test
    public void traiterEnregistrement_ErreursValidation_ChampsVides() {
        // Client vide, tous les champs requis vont echouer
        Client c = new Client();
        c.setCodePostal("123"); // Format invalide (!= 5 chiffres)

        String[] resultats = service.traiterEnregistrementClient(c);
        List<String> erreurs = Arrays.asList(resultats);

        assertEquals(6, erreurs.size());
        assertTrue(erreurs.contains(ClientService.RETOUR_NOM_OBLIGATOIRE));
        assertTrue(erreurs.contains(ClientService.RETOUR_ADRESSE_OBLIGATOIRE));
        assertTrue(erreurs.contains(ClientService.RETOUR_VILLE_OBLIGATOIRE));
        assertTrue(erreurs.contains(ClientService.RETOUR_CP_FORMAT));
        assertTrue(erreurs.contains(ClientService.PREFIXE_TEL
                + Client.CODE_TEL_OBLIGATOIRE));
        assertTrue(erreurs.contains(ClientService.PREFIXE_MAIL
                + Client.CODE_MAIL_OBLIGATOIRE));
    }

    @Test
    public void validerDonnees_Erreur_CodePostalVide() {
        Client c = creerClientValide();
        c.setCodePostal(""); // Doit declencher l'erreur CP obligatoire

        String[] resultats = service.traiterEnregistrementClient(c);
        List<String> erreurs = Arrays.asList(resultats);

        assertTrue(erreurs.contains(ClientService.RETOUR_CP_OBLIGATOIRE));
    }

    // -------------------------------------------------------------------------
    // TESTS : SUPPRESSION
    // -------------------------------------------------------------------------

    @Test
    public void supprimerClient_Succes() throws Exception {
        Client c = new Client();
        c.setId("ID123");

        boolean succes = service.supprimerClient(c);

        assertTrue(succes);
        verify(clientStockageMock).supprimerDansLocal("ID123");
    }

    @Test
    public void supprimerClient_Echec_SiNull() {
        assertFalse(service.supprimerClient(null));
    }

    @Test
    public void supprimerClientParId_Echec_SiException() throws Exception {
        doThrow(new JSONException("Err"))
                .when(clientStockageMock).supprimerDansLocal(anyString());

        boolean succes = service.supprimerClientParId("ID123");

        assertFalse(succes); // L'exception est attrapee
    }

    // -------------------------------------------------------------------------
    // TESTS : RECUPERATION
    // -------------------------------------------------------------------------

    @Test
    public void recupererTousLesClients_Succes() throws Exception {
        List<Client> mockListe = new ArrayList<>();
        mockListe.add(new Client());
        when(clientStockageMock.recupererListeComplete()).thenReturn(mockListe);

        List<Client> liste = service.recupererTousLesClientsLocaux();

        assertEquals(1, liste.size());
    }

    @Test
    public void recupererTousLesClients_Echec_RetourneListeVide()
            throws Exception {
        when(clientStockageMock.recupererListeComplete())
                .thenThrow(new IOException());

        List<Client> liste = service.recupererTousLesClientsLocaux();

        assertTrue(liste.isEmpty());
    }

    @Test
    public void recupererClientParId_Trouve() throws Exception {
        List<Client> mockListe = new ArrayList<>();
        Client c1 = new Client(); c1.setId("A1");
        Client c2 = new Client(); c2.setId("B2");
        mockListe.add(c1);
        mockListe.add(c2);

        when(clientStockageMock.recupererListeComplete()).thenReturn(mockListe);

        Client trouve = service.recupererClientParId("B2");

        assertEquals("B2", trouve.getId());
    }

    @Test
    public void recupererClientParId_NonTrouve_Ou_Invalide() throws Exception {
        List<Client> mockListe = new ArrayList<>();
        Client c1 = new Client(); c1.setId("A1");
        mockListe.add(c1);

        when(clientStockageMock.recupererListeComplete()).thenReturn(mockListe);

        assertNull(service.recupererClientParId("X99")); // Non present
        assertNull(service.recupererClientParId(""));    // Chaine vide
        assertNull(service.recupererClientParId(null));  // Null
    }

    // -------------------------------------------------------------------------
    // HELPERS
    // -------------------------------------------------------------------------

    /**
     * Genere un client avec toutes les regles de gestion strictement valides.
     */
    private Client creerClientValide() {
        Client c = new Client();
        c.setNom("Dupont");
        c.setAdresse("1 rue de la Paix");
        c.setVille("Paris");
        c.setCodePostal("75000");
        c.setTelephone("0102030405"); // 10 chiffres commencant par 0
        c.setMail("jean@test.com"); // Mail valide avec @ et .
        return c;
    }

    /**
     * Injecte un mock dans un champ prive de la classe testee.
     */
    private void injecterChampPrive(String nomChamp, Object valeur)
            throws Exception {
        Field field = ClientService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(service, valeur);
    }
}