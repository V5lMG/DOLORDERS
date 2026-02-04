/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * NavigationServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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

/**
 * Tests unitaires purs (JVM) pour MenuNavigationService.
 * Vérifie la logique de routage (Switch case), la gestion du tiroir
 * et la création des Intents sans utiliser l'émulateur Android.
 */
public class NavigationServiceTest {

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
        if (mockedToast != null) mockedToast.close();
    }

    @Test
    public void ouvrirTiroir_AppelleOpenDrawer() {
        menuNavigationService.ouvrirTiroir(tiroir);

        // GravityCompat.START est une constante Android, on vérifie l'appel avec cet int
        verify(tiroir).openDrawer(GravityCompat.START);
    }

    @Test
    public void fermerTiroir_AppelleCloseDrawer() {
        menuNavigationService.fermerTiroir(tiroir);

        verify(tiroir).closeDrawer(GravityCompat.START);
    }

    @Test
    public void gererNavigation_VersClients_LanceNouvelleActivite() {
        // Contexte : On est sur l'Accueil, on veut aller vers Clients
        Activity activiteCourante = mock(AccueilActivite.class);

        // Interception du constructeur new Intent(...)
        try (MockedConstruction<Intent> mockedIntent = Mockito.mockConstruction(Intent.class)) {

            // Action
            menuNavigationService.gererNavigation(activiteCourante, tiroir, R.id.nav_clients);

            // Vérification 1 : L'intent a été créé avec la bonne classe cible
            Intent intentCree = mockedIntent.constructed().get(0);
            // On ne peut pas vérifier les arguments du constructeur facilement avec Mockito simple,
            // mais on vérifie que startActivity a été appelé avec cet objet.
            verify(activiteCourante).startActivity(intentCree);

            // Vérification 2 : Le tiroir est bien fermé après le clic
            verify(tiroir).closeDrawer(GravityCompat.START);
        }
    }

    @Test
    public void gererNavigation_VersCreerClient_LanceNouvelleActivite() {
        Activity activiteCourante = mock(AccueilActivite.class);

        try (MockedConstruction<Intent> mockedIntent = Mockito.mockConstruction(Intent.class)) {
            menuNavigationService.gererNavigation(activiteCourante, tiroir, R.id.nav_creer_client);

            verify(activiteCourante).startActivity(any(Intent.class));
            verify(tiroir).closeDrawer(GravityCompat.START);
        }
    }

    @Test
    public void gererNavigation_VersMemePage_AfficheToastEtNeLanceRien() {
        // Contexte : On est DÉJÀ sur la page Clients
        Activity activiteCourante = mock(ClientActivite.class);

        try (MockedConstruction<Intent> mockedIntent = Mockito.mockConstruction(Intent.class)) {

            // Action : On clique sur le bouton "Clients"
            menuNavigationService.gererNavigation(activiteCourante, tiroir, R.id.nav_clients);

            // Vérification 1 : Un Toast est affiché
            mockedToast.verify(() -> Toast.makeText(eq(activiteCourante), any(String.class), eq(Toast.LENGTH_SHORT)));

            // Vérification 2 : Aucune nouvelle activité n'est lancée
            verify(activiteCourante, never()).startActivity(any());

            // Le tiroir se ferme quand même (UX standard)
            verify(tiroir).closeDrawer(GravityCompat.START);
        }
    }

    @Test
    public void gererNavigation_FonctionnaliteNonImplementee_NeFaitRien() {
        Activity activiteCourante = mock(AccueilActivite.class);

        // Cas : "Incoming Soon" (ex: Synchro)
        // Le code actuel définit un messageToast mais ne l'affiche pas et targetActivity reste null
        menuNavigationService.gererNavigation(activiteCourante, tiroir, R.id.nav_synchro_donnees);

        verify(activiteCourante, never()).startActivity(any());
        // Le tiroir se ferme toujours
        verify(tiroir).closeDrawer(GravityCompat.START);
    }
}