/*
 * Pas de copyright ni de droit d'auteur           29/01/2026
 * EtatReseauTest.java
 */
package fr.dolorders.modele.reseau;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Tests unitaires complets pour EtatReseau.
 * Utilise Robolectric pour gérer les objets Android (NetworkRequest, etc.)
 * et Mockito pour vérifier les interactions.
 *
 * Couvre :
 * 1. La détection instantanée (estConnecte).
 * 2. L'enregistrement de la surveillance.
 * 3. Le cycle de vie des callbacks (onAvailable, onLost).
 * 4. La gestion des cas d'erreur (null).
 *
 * @author Valentin Munier-Génie
 */
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class EtatReseauTest {

    @Mock
    private Context context;

    @Mock
    private ConnectivityManager connectivityManager;

    @Mock
    private Network network;

    @Mock
    private NetworkCapabilities capabilities;

    @Mock
    private EtatReseau.ReseauListener listener;

    /**
     * Initialisation des mocks avant chaque test.
     */
    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Liaison du Context au ConnectivityManager mocké
        doReturn(connectivityManager).when(context).getSystemService(Context.CONNECTIVITY_SERVICE);

        // Configuration par défaut : un réseau actif existe
        when(connectivityManager.getActiveNetwork()).thenReturn(network);
        when(connectivityManager.getNetworkCapabilities(network)).thenReturn(capabilities);
    }

    // -------------------------------------------------------------------------
    // 1. Tests de la méthode statique : estConnecte()
    // -------------------------------------------------------------------------

    @Test
    public void estConnecte_RetourneVrai_SiInternetEtValide() {
        configurerCapacites(true, true); // Internet + Validated

        assertTrue("Doit être connecté si Internet + Validé",
                EtatReseau.estConnecte(context));
    }

    @Test
    public void estConnecte_RetourneFaux_SiPasInternet() {
        configurerCapacites(false, true); // Pas Internet

        assertFalse("Ne doit pas être connecté sans capacité Internet",
                EtatReseau.estConnecte(context));
    }

    @Test
    public void estConnecte_RetourneFaux_SiPasValide() {
        configurerCapacites(true, false); // Pas Validé (ex: Portail Captif)

        assertFalse("Ne doit pas être connecté si non validé",
                EtatReseau.estConnecte(context));
    }

    @Test
    public void estConnecte_RetourneFaux_SiAucunReseau() {
        when(connectivityManager.getActiveNetwork()).thenReturn(null);

        assertFalse("Ne doit pas être connecté si aucun réseau actif",
                EtatReseau.estConnecte(context));
    }

    // -------------------------------------------------------------------------
    // 2. Tests de la méthode : demarrerSurveillance()
    // -------------------------------------------------------------------------

    @Test
    public void demarrerSurveillance_EnregistreCallbackAuSysteme() {
        // Act
        ConnectivityManager.NetworkCallback callback =
                EtatReseau.demarrerSurveillance(context, listener);

        // Assert
        assertNotNull("Le callback retourné ne doit pas être null", callback);

        // Vérifie que registerNetworkCallback a bien été appelé avec une Request et un Callback
        verify(connectivityManager).registerNetworkCallback(
                any(NetworkRequest.class),
                eq(callback)
        );
    }

    @Test
    public void demarrerSurveillance_RetourneNull_SiParametresInvalides() {
        assertNull(EtatReseau.demarrerSurveillance(null, listener));
        assertNull(EtatReseau.demarrerSurveillance(context, null));
    }

    // -------------------------------------------------------------------------
    // 3. Tests de la logique interne du Callback (Private Methods Logic)
    // -------------------------------------------------------------------------

    /**
     * Ce test est crucial : il capture le callback créé en interne par EtatReseau
     * et simule des événements système (onAvailable, onLost) pour vérifier
     * que le Listener est bien notifié.
     */
    @Test
    public void callback_LogiqueInterne_NotifieListenerCorrectement() {
        // 1. Démarrer la surveillance et capturer le callback passé au système
        ArgumentCaptor<ConnectivityManager.NetworkCallback> captor =
                ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);

        EtatReseau.demarrerSurveillance(context, listener);

        verify(connectivityManager).registerNetworkCallback(any(), captor.capture());
        ConnectivityManager.NetworkCallback internalCallback = captor.getValue();

        // 2. Simuler: Réseau disponible avec Internet et Validé
        configurerCapacites(true, true);

        // On simule l'appel système "onAvailable"
        internalCallback.onAvailable(network);

        // Vérif: Le listener doit recevoir onConnecte()
        verify(listener, times(1)).onConnecte();
        verify(listener, never()).onDeconnecte();

        // Reset du mock listener pour la suite
        org.mockito.Mockito.reset(listener);

        // 3. Simuler: Perte du réseau
        // On simule l'appel système "onLost"
        internalCallback.onLost(network);

        // Vérif: Le listener doit recevoir onDeconnecte()
        verify(listener, times(1)).onDeconnecte();
    }

    @Test
    public void callback_ChangementCapacites_GereValidation() {
        // Capture du callback
        ArgumentCaptor<ConnectivityManager.NetworkCallback> captor =
                ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);
        EtatReseau.demarrerSurveillance(context, listener);
        verify(connectivityManager).registerNetworkCallback(any(), captor.capture());
        ConnectivityManager.NetworkCallback internalCallback = captor.getValue();

        // Cas A : Le réseau change et perd la validation
        configurerCapacites(true, false); // Internet OK, mais plus Validé
        internalCallback.onCapabilitiesChanged(network, capabilities);

        verify(listener).onDeconnecte();

        // Reset
        org.mockito.Mockito.reset(listener);

        // Cas B : Le réseau change et redevient valide
        configurerCapacites(true, true);
        internalCallback.onCapabilitiesChanged(network, capabilities);

        verify(listener).onConnecte();
    }

    // -------------------------------------------------------------------------
    // 4. Tests de la méthode : arreterSurveillance()
    // -------------------------------------------------------------------------

    @Test
    public void arreterSurveillance_DesenregistreCallback() {
        ConnectivityManager.NetworkCallback callbackMock = mock(ConnectivityManager.NetworkCallback.class);

        EtatReseau.arreterSurveillance(context, callbackMock);

        verify(connectivityManager).unregisterNetworkCallback(callbackMock);
    }

    @Test
    public void arreterSurveillance_NeFaitRien_SiCallbackNull() {
        EtatReseau.arreterSurveillance(context, null);
        verify(connectivityManager, never())
                .unregisterNetworkCallback(any(ConnectivityManager.NetworkCallback.class));
    }

    // -------------------------------------------------------------------------
    // Helpers (Clean Code)
    // -------------------------------------------------------------------------

    /**
     * Configure le mock des capacités réseau.
     */
    private void configurerCapacites(boolean hasInternet, boolean isValidated) {
        when(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                .thenReturn(hasInternet);
        when(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                .thenReturn(isValidated);
    }
}