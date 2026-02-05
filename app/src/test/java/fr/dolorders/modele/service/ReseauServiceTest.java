/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * ReseauServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

import android.app.Activity;
import android.net.ConnectivityManager;
import android.widget.ImageView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import fr.dolorders.R;
import fr.dolorders.modele.reseau.EtatReseau;

/**
 * Tests unitaires purs (JVM) pour ReseauService.
 * Ce test valide :
 * 1. L'initialisation de l'état réseau (Synchronisation UI immédiate).
 * 2. La propagation des événements réseau (via capture du listener).
 * 3. L'exécution correcte sur le Thread UI (via mocking de runOnUiThread).
 */
public class ReseauServiceTest {

    @Mock
    private Activity activity;

    @Mock
    private ImageView iconeWifi;

    @Mock
    private ReseauService.RappelReseau rappelReseau;

    @Mock
    private ConnectivityManager.NetworkCallback networkCallback;

    private MockedStatic<EtatReseau> mockedEtatReseau;
    private ReseauService reseauService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        reseauService = new ReseauService();

        // Mocking de la classe statique EtatReseau
        mockedEtatReseau = Mockito.mockStatic(EtatReseau.class);

        // Simulation : demarrerSurveillance retourne un objet callback Android bidon
        mockedEtatReseau.when(() -> EtatReseau.demarrerSurveillance(any(), any()))
                .thenReturn(networkCallback);

        // Simulation critique : Activity.runOnUiThread doit exécuter le code immédiatement
        // sans cela, le code à l'intérieur du lambda ne serait jamais testé
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            runnable.run();
            return null;
        }).when(activity).runOnUiThread(any(Runnable.class));
    }

    @After
    public void tearDown() {
        // Fermeture indispensable du mock statique
        if (mockedEtatReseau != null) {
            mockedEtatReseau.close();
        }
    }

    @Test
    public void demarrerSurveillance_InitialiseEtatConnecte() {
        // Simulation : EtatReseau dit qu'on est connectés au démarrage
        mockedEtatReseau.when(() -> EtatReseau.estConnecte(activity)).thenReturn(true);

        reseauService.demarrerSurveillance(activity, iconeWifi, rappelReseau);

        // Vérification : L'icône passe immédiatement au vert
        verify(iconeWifi).setImageResource(R.drawable.ic_wifi_on);
    }

    @Test
    public void demarrerSurveillance_InitialiseEtatDeconnecte() {
        // Simulation : Pas de connexion au démarrage
        mockedEtatReseau.when(() -> EtatReseau.estConnecte(activity)).thenReturn(false);

        reseauService.demarrerSurveillance(activity, iconeWifi, rappelReseau);

        // Vérification : L'icône passe au gris/rouge
        verify(iconeWifi).setImageResource(R.drawable.ic_wifi_off);
    }

    @Test
    public void changementEtat_Deconnecte_MetAJourUiEtNotifie() {
        // 1. Démarrage de la surveillance (provoque le 1er appel à setImageResource)
        reseauService.demarrerSurveillance(activity, iconeWifi, rappelReseau);
        Mockito.clearInvocations(iconeWifi);

        // 2. Capture du Listener interne créé par ReseauService
        ArgumentCaptor<EtatReseau.ReseauListener> captor =
                ArgumentCaptor.forClass(EtatReseau.ReseauListener.class);

        mockedEtatReseau.verify(() -> EtatReseau.demarrerSurveillance(eq(activity), captor.capture()));
        EtatReseau.ReseauListener listenerInterne = captor.getValue();

        // 3. Simulation de la perte de réseau (provoque le 2ème appel)
        listenerInterne.onDeconnecte();

        // 4. Vérifications
        // Maintenant, Mockito ne voit qu'un seul appel (celui de l'étape 3)
        verify(iconeWifi).setImageResource(R.drawable.ic_wifi_off);
        verify(rappelReseau).onDeconnecte();
    }

    @Test
    public void changementEtat_Connecte_MetAJourUiEtNotifie() {
        reseauService.demarrerSurveillance(activity, iconeWifi, rappelReseau);

        ArgumentCaptor<EtatReseau.ReseauListener> captor =
                ArgumentCaptor.forClass(EtatReseau.ReseauListener.class);

        mockedEtatReseau.verify(() -> EtatReseau.demarrerSurveillance(eq(activity), captor.capture()));

        // Simulation du retour du réseau
        captor.getValue().onConnecte();

        // Vérifications
        verify(iconeWifi).setImageResource(R.drawable.ic_wifi_on);
        verify(rappelReseau).onConnecte();
    }

    @Test
    public void arreterSurveillance_DelegueAEtatReseau() {
        // On doit d'abord démarrer pour initialiser le callback interne
        reseauService.demarrerSurveillance(activity, iconeWifi, rappelReseau);

        reseauService.arreterSurveillance(activity);

        // Vérifie qu'on appelle bien la méthode statique avec le bon callback
        mockedEtatReseau.verify(() -> EtatReseau.arreterSurveillance(eq(activity), eq(networkCallback)));
    }

    @Test
    public void appliquerEtatReseau_NePlantePas_SiIconeNull() {
        // Test de robustesse : Si l'ImageView est nulle (ex: pas encore chargée), pas de crash
        reseauService.demarrerSurveillance(activity, null, rappelReseau);

        // Aucune interaction mockée, pas d'exception levée
    }
}