package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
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
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.modele.stockage.CommandeStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

public class CommandeServiceTest {

    @Mock
    private Context context;

    @Mock
    private CommandeStockage commandeStockageMock;

    @Mock
    private PreferenceService preferenceServiceMock;

    private MockedStatic<DateUtilitaire> mockedDateUtilitaire;

    private CommandeService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        when(context.getApplicationContext()).thenReturn(context);

        service = new CommandeService(context);

        injecterChampPrive("stockage", commandeStockageMock);
        injecterChampPrive("preferenceService", preferenceServiceMock);

        mockedDateUtilitaire = Mockito.mockStatic(DateUtilitaire.class);
        mockedDateUtilitaire.when(DateUtilitaire::getMaintenantDate)
                .thenReturn("2026-02-05 12:00:00");

        when(preferenceServiceMock.getUtilisateurId()).thenReturn(42);
    }

    @After
    public void tearDown() {
        if (mockedDateUtilitaire != null) {
            mockedDateUtilitaire.close();
        }
    }

    @Test
    public void sauvegarderNouvelleCommande_Succes() throws Exception {
        Client client = new Client();
        client.setId("CLI1");
        client.setNom("Alice");

        List<LigneCommande> lignes = new ArrayList<>();
        lignes.add(mock(LigneCommande.class));

        boolean resultat = service.sauvegarderNouvelleCommande(
                client, lignes, 150.50);

        assertTrue(resultat);
        verify(commandeStockageMock).ajouterCommandeLocal(any(Commande.class));
    }

    @Test
    public void sauvegarderNouvelleCommande_Echec_Invalide() {
        Client client = new Client();
        List<LigneCommande> lignesVides = new ArrayList<>();

        assertFalse(service.sauvegarderNouvelleCommande(null, null, 10));
        assertFalse(service.sauvegarderNouvelleCommande(client, null, 10));
        assertFalse(service.sauvegarderNouvelleCommande(
                client, lignesVides, 10));
    }

    @Test
    public void sauvegarderNouvelleCommande_Echec_Exception() throws Exception {
        Client client = new Client();
        List<LigneCommande> lignes = new ArrayList<>();
        lignes.add(mock(LigneCommande.class));

        doThrow(new IOException()).when(commandeStockageMock)
                .ajouterCommandeLocal(any(Commande.class));

        boolean resultat = service.sauvegarderNouvelleCommande(
                client, lignes, 10);

        assertFalse(resultat);
    }

    @Test
    public void recupererToutesLesCommandesLocales_Succes() throws Exception {
        List<Commande> fausseListe = new ArrayList<>();
        fausseListe.add(new Commande());
        when(commandeStockageMock.recupererToutesLesCommandes())
                .thenReturn(fausseListe);

        List<Commande> liste = service.recupererToutesLesCommandesLocales();

        assertEquals(1, liste.size());
    }

    @Test
    public void recupererToutesLesCommandesLocales_Exception() throws Exception {
        when(commandeStockageMock.recupererToutesLesCommandes())
                .thenThrow(new JSONException("Erreur"));

        List<Commande> liste = service.recupererToutesLesCommandesLocales();

        assertTrue(liste.isEmpty());
    }

    @Test
    public void recupererCommandesParClient_FiltreCorrectement()
            throws Exception {
        List<Commande> toutes = new ArrayList<>();
        Commande c1 = new Commande(); c1.setIdClient("C1");
        Commande c2 = new Commande(); c2.setIdClient("C2");
        Commande c3 = new Commande(); c3.setIdClient("C1");
        toutes.add(c1); toutes.add(c2); toutes.add(c3);

        when(commandeStockageMock.recupererToutesLesCommandes())
                .thenReturn(toutes);

        List<Commande> resultats = service.recupererCommandesParClient("C1");

        assertEquals(2, resultats.size());
    }

    @Test
    public void supprimerCommande_Succes() throws Exception {
        Commande c = new Commande();
        c.setIdLocal("LOCAL1");

        boolean resultat = service.supprimerCommande(c);

        assertTrue(resultat);
        verify(commandeStockageMock).supprimerDansLocal("LOCAL1");
    }

    @Test
    public void supprimerCommande_Exception() throws Exception {
        Commande c = new Commande();
        c.setIdLocal("LOCAL1");

        doThrow(new RuntimeException()).when(commandeStockageMock)
                .supprimerDansLocal(anyString());

        boolean resultat = service.supprimerCommande(c);

        assertFalse(resultat);
    }

    @Test
    public void modifierCommandeLocal_Succes() throws Exception {
        Commande c = new Commande();

        boolean resultat = service.modifierCommandeLocal(c);

        assertTrue(resultat);
        verify(commandeStockageMock).modifierCommandeLocal(c);
    }

    @Test
    public void modifierCommandeLocal_Exception() throws Exception {
        Commande c = new Commande();

        doThrow(new IOException()).when(commandeStockageMock)
                .modifierCommandeLocal(c);

        boolean resultat = service.modifierCommandeLocal(c);

        assertFalse(resultat);
    }

    @Test
    public void filtrerCommandesParClient_CasNominal() {
        List<Commande> source = new ArrayList<>();
        Commande c1 = new Commande(); c1.setNomClient("Alice Dupont");
        Commande c2 = new Commande(); c2.setNomClient("Bob");
        Commande c3 = new Commande(); c3.setNomClient(null);
        source.add(c1); source.add(c2); source.add(c3);

        List<Commande> resultats = service.filtrerCommandesParClient(
                source, "ali");

        assertEquals(1, resultats.size());
        assertEquals("Alice Dupont", resultats.get(0).getNomClient());
    }

    @Test
    public void filtrerCommandesParClient_FiltreVide() {
        List<Commande> source = new ArrayList<>();
        source.add(new Commande());

        List<Commande> r1 = service.filtrerCommandesParClient(source, null);
        List<Commande> r2 = service.filtrerCommandesParClient(source, "   ");

        assertEquals(1, r1.size());
        assertEquals(1, r2.size());
    }

    @Test
    public void calculerQuantiteTotale_Succes() {
        Commande c = new Commande();
        List<LigneCommande> lignes = new ArrayList<>();

        LigneCommande l1 = mock(LigneCommande.class);
        when(l1.getQuantite()).thenReturn(3);

        LigneCommande l2 = mock(LigneCommande.class);
        when(l2.getQuantite()).thenReturn(5);

        lignes.add(l1);
        lignes.add(l2);
        c.setLignes(lignes);

        int total = service.calculerQuantiteTotale(c);

        assertEquals(8, total);
    }

    @Test
    public void calculerQuantiteTotale_Null() {
        assertEquals(0, service.calculerQuantiteTotale(null));
        assertEquals(0, service.calculerQuantiteTotale(new Commande()));
    }

    private void injecterChampPrive(String nomChamp, Object valeur)
            throws Exception {
        Field field = CommandeService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(service, valeur);
    }
}