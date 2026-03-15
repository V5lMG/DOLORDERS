/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * MenuNavigationServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import fr.dolorders.R;
import fr.dolorders.controleur.AccueilActivite;
import fr.dolorders.controleur.ClientActivite;
import fr.dolorders.controleur.CommandeActivite;

/**
 * Tests unitaires purs (JVM) pour MenuNavigationService.
 * Vérifie la logique de routage, la gestion du tiroir,
 * l'appel direct aux méthodes d'activités et la création des Intents.
 */
public class MenuNavigationServiceTest {

    @Mock
    private DrawerLayout tiroir;

    private MockedStatic<Toast> mockedToast;
    private MenuNavigationService menuNavigationService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        menuNavigationService = new MenuNavigationService();

        // Simulation statique du Toast pour éviter les crashs JVM
        mockedToast = Mockito.mockStatic(Toast.class);
        Toast mockToastInstance = mock(Toast.class);
        mockedToast.when(() -> Toast.makeText(any(), any(), anyInt())).thenReturn(mockToastInstance);
    }

    @After
    public void tearDown() {
        if (mockedToast != null) {
            mockedToast.close();
        }
    }

    // =========================================================================
    // TESTS DU TIROIR (OUVERTURE / FERMETURE / NULL SAFETY)
    // =========================================================================

    @Test
    public void ouvrirTiroir_AppelleOpenDrawer() {
        menuNavigationService.ouvrirTiroir(tiroir);
        verify(tiroir).openDrawer(GravityCompat.START);
    }

    @Test
    public void ouvrirTiroir_NePlantePas_SiTiroirNull() {
        menuNavigationService.ouvrirTiroir(null);
        // Aucune exception ne doit être levée
    }

    @Test
    public void fermerTiroir_AppelleCloseDrawer() {
        menuNavigationService.fermerTiroir(tiroir);
        verify(tiroir).closeDrawer(GravityCompat.START);
    }

    @Test
    public void fermerTiroir_NePlantePas_SiTiroirNull() {
        menuNavigationService.fermerTiroir(null);
        // Aucune exception ne doit être levée
    }

    // =========================================================================
    // TESTS DU ROUTAGE : ACTION_CREER_CLIENT
    // =========================================================================

    @Test
    public void gererNavigation_CreerClient_DepuisAccueil_AppelleMethodeDirectement() {
        AccueilActivite accueil = mock(AccueilActivite.class);

        boolean traite = menuNavigationService.gererNavigation(accueil, tiroir, R.id.nav_creer_client);

        assertTrue(traite);
        verify(tiroir).closeDrawer(GravityCompat.START);
        verify(accueil).onClickCreerClient(null);
        verify(accueil, never()).startActivity(any()); // Pas d'intent lancé
    }

    @Test
    public void gererNavigation_CreerClient_DepuisClientActivite_AppelleMethodeDirectement() {
        ClientActivite clientActivite = mock(ClientActivite.class);

        boolean traite = menuNavigationService.gererNavigation(clientActivite, tiroir, R.id.nav_creer_client);

        assertTrue(traite);
        verify(clientActivite).onClickAjouterClient(null);
        verify(clientActivite, never()).startActivity(any());
    }

    @Test
    public void gererNavigation_CreerClient_DepuisAutreActivite_LanceIntent() {
        CommandeActivite commandeActivite = mock(CommandeActivite.class);

        try (MockedConstruction<Intent> mockedIntent = Mockito.mockConstruction(Intent.class)) {
            boolean traite = menuNavigationService.gererNavigation(commandeActivite, tiroir, R.id.nav_creer_client);

            assertTrue(traite);
            verify(commandeActivite).startActivity(any(Intent.class));
        }
    }

    // =========================================================================
    // TESTS DU ROUTAGE : TRANSFERT (SYNCHRO / ENVOI)
    // =========================================================================

    @Test
    public void gererNavigation_Synchro_DepuisAccueil_AppelleMethodeDirectement() {
        AccueilActivite accueil = mock(AccueilActivite.class);

        menuNavigationService.gererNavigation(accueil, tiroir, R.id.nav_synchro_donnees);

        verify(accueil).lancerMultiSynchronisationDepuisMenu();
        verify(accueil, never()).startActivity(any());
    }

    @Test
    public void gererNavigation_Envoi_DepuisAccueil_AppelleMethodeDirectement() {
        AccueilActivite accueil = mock(AccueilActivite.class);

        menuNavigationService.gererNavigation(accueil, tiroir, R.id.nav_envoi_donnees);

        verify(accueil).onClickEnvoyerDonnees(null);
        verify(accueil, never()).startActivity(any());
    }

    @Test
    public void gererNavigation_Synchro_DepuisAutreActivite_LanceIntentAvecExtra() {
        CommandeActivite commandeActivite = mock(CommandeActivite.class);

        try (MockedConstruction<Intent> mockedIntent = Mockito.mockConstruction(Intent.class)) {
            menuNavigationService.gererNavigation(commandeActivite, tiroir, R.id.nav_synchro_donnees);

            Intent intentCree = mockedIntent.constructed().get(0);
            verify(intentCree).putExtra("LANCER_SYNC", true); // Vérifie que l'extra est bien injecté
            verify(commandeActivite).startActivity(intentCree);
        }
    }

    // =========================================================================
    // TESTS DU ROUTAGE : NAVIGATION CLASSIQUE ET TOAST (MÊME PAGE)
    // =========================================================================

    @Test
    public void gererNavigation_VersNouvellePage_LanceActivite() {
        AccueilActivite accueil = mock(AccueilActivite.class); // On est sur Accueil

        try (MockedConstruction<Intent> mockedIntent = Mockito.mockConstruction(Intent.class)) {
            // On navigue vers Commandes
            boolean traite = menuNavigationService.gererNavigation(accueil, tiroir, R.id.nav_commandes);

            assertTrue(traite);
            verify(accueil).startActivity(any(Intent.class));
        }
    }

    @Test
    public void gererNavigation_VersMemePage_AfficheToastEtNeLanceRien() {
        ClientActivite clientActivite = mock(ClientActivite.class); // On est DÉJÀ sur Client

        // Simulation des retours de getString() pour éviter les NullPointerException lors du formatage du Toast
        when(clientActivite.getString(anyInt())).thenReturn("Page Clients");
        when(clientActivite.getString(eq(R.string.msg_deja_sur_page), any(Object[].class))).thenReturn("Vous êtes déjà sur la page Clients");

        try (MockedConstruction<Intent> mockedIntent = Mockito.mockConstruction(Intent.class)) {

            // Clic sur l'onglet Clients
            boolean traite = menuNavigationService.gererNavigation(clientActivite, tiroir, R.id.nav_clients);

            assertTrue(traite);

            // Vérifie l'apparition du Toast
            mockedToast.verify(() -> Toast.makeText(eq(clientActivite), any(String.class), eq(Toast.LENGTH_SHORT)));

            // Vérifie qu'aucun intent n'a été lancé
            verify(clientActivite, never()).startActivity(any());
        }
    }

    // =========================================================================
    // TEST DE L'ÉCHEC (ID INCONNU)
    // =========================================================================

    @Test
    public void gererNavigation_IdInconnu_RetourneFalse() {
        Activity activiteCourante = mock(Activity.class);
        int menuIdInconnu = 999999;

        boolean traite = menuNavigationService.gererNavigation(activiteCourante, tiroir, menuIdInconnu);

        assertFalse("Un ID non géré doit retourner false", traite);
        verify(activiteCourante, never()).startActivity(any());
    }
}