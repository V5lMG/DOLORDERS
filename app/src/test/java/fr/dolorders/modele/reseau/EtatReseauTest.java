/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * EtatReseauTest.java
 */
package fr.dolorders.modele.reseau;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

/**
 * Tests unitaires purs (JVM) pour EtatReseau.
 * Corrige le NullPointerException du Builder Android via MockedConstruction.
 */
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

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        when(context.getSystemService(Context.CONNECTIVITY_SERVICE)).thenReturn(connectivityManager);
        when(connectivityManager.getActiveNetwork()).thenReturn(network);
        when(connectivityManager.getNetworkCapabilities(network)).thenReturn(capabilities);
    }

    /**
     * Tests de la méthode estConnecte().
     */
    @Test
    public void estConnecte_Vrai_SiInternetEtValide() {
        simulerCapacites(true, true);
        assertTrue("Devrait être connecté", EtatReseau.estConnecte(context));
    }

    @Test
    public void estConnecte_Faux_SiPasInternet() {
        simulerCapacites(false, true);
        assertFalse("Ne devrait pas être connecté sans capacité INTERNET", EtatReseau.estConnecte(context));
    }

    @Test
    public void estConnecte_Faux_SiPasValide() {
        simulerCapacites(true, false);
        assertFalse("Ne devrait pas être connecté si non VALIDATED", EtatReseau.estConnecte(context));
    }

    @Test
    public void estConnecte_Faux_SiAucunReseauActif() {
        when(connectivityManager.getActiveNetwork()).thenReturn(null);
        assertFalse("Ne devrait pas être connecté si aucun réseau", EtatReseau.estConnecte(context));
    }

    @Test
    public void estConnecte_Faux_SiContextNull() {
        assertFalse(EtatReseau.estConnecte(null));
    }

    /**
     * Tests de la méthode demarrerSurveillance().
     * Utilise un MockedConstruction pour simuler le NetworkRequest.Builder.
     */
    @Test
    public void demarrerSurveillance_EnregistreCallbackAuSysteme() {
        // Le try-with-resources assure que le mock est fermé à la fin du test
        try (MockedConstruction<NetworkRequest.Builder> mocked = configurerMockBuilder()) {

            // Act
            ConnectivityManager.NetworkCallback callback = EtatReseau.demarrerSurveillance(context, listener);

            // Assert
            assertNotNull(callback);
            verify(connectivityManager).registerNetworkCallback(
                    any(NetworkRequest.class),
                    any(ConnectivityManager.NetworkCallback.class)
            );
        }
    }

    /**
     * Tests de la logique interne du NetworkCallback.
     */
    @Test
    public void callback_AppelleListener_QuandReseauDisponible() {
        try (MockedConstruction<NetworkRequest.Builder> mocked = configurerMockBuilder()) {
            ArgumentCaptor<ConnectivityManager.NetworkCallback> captor =
                    ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);

            EtatReseau.demarrerSurveillance(context, listener);

            verify(connectivityManager).registerNetworkCallback(any(), captor.capture());
            ConnectivityManager.NetworkCallback callbackInterne = captor.getValue();

            simulerCapacites(true, true);
            callbackInterne.onAvailable(network);

            verify(listener).onConnecte();
            verify(listener, never()).onDeconnecte();
        }
    }

    @Test
    public void callback_AppelleListener_QuandReseauPerdu() {
        try (MockedConstruction<NetworkRequest.Builder> mocked = configurerMockBuilder()) {
            ArgumentCaptor<ConnectivityManager.NetworkCallback> captor =
                    ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);

            EtatReseau.demarrerSurveillance(context, listener);
            verify(connectivityManager).registerNetworkCallback(any(), captor.capture());
            ConnectivityManager.NetworkCallback callbackInterne = captor.getValue();

            callbackInterne.onLost(network);

            verify(listener).onDeconnecte();
            verify(listener, never()).onConnecte();
        }
    }

    /**
     * Tests de la méthode arreterSurveillance().
     */
    @Test
    public void arreterSurveillance_DesenregistreCallback() {
        ConnectivityManager.NetworkCallback callbackMock = mock(ConnectivityManager.NetworkCallback.class);
        EtatReseau.arreterSurveillance(context, callbackMock);
        verify(connectivityManager).unregisterNetworkCallback(callbackMock);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void simulerCapacites(boolean hasInternet, boolean isValidated) {
        when(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                .thenReturn(hasInternet);
        when(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                .thenReturn(isValidated);
    }

    /**
     * Configure Mockito pour intercepter la création de "new NetworkRequest.Builder()".
     * Force le mock à retourner "this" (lui-même) lors des appels chaînés,
     * évitant ainsi le NullPointerException.
     */
    private MockedConstruction<NetworkRequest.Builder> configurerMockBuilder() {
        return Mockito.mockConstruction(NetworkRequest.Builder.class,
                (mock, context) -> {
                    // Fluent Interface : chaque méthode retourne le mock lui-même
                    when(mock.addCapability(anyInt())).thenReturn(mock);
                    when(mock.addTransportType(anyInt())).thenReturn(mock);
                    when(mock.build()).thenReturn(mock(NetworkRequest.class));
                });
    }
}