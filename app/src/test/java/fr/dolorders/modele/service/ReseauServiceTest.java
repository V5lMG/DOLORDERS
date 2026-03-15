/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * ReseauServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.util.Log;
import android.widget.ImageView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import fr.dolorders.R;

/**
 * Tests unitaires purs (JVM) pour ReseauService.
 * Couvre la gestion des callbacks réseau, la mise à jour UI (runOnUiThread) 
 * et la gestion du cycle de vie du listener.
 */
public class ReseauServiceTest {

    @Mock
    private Activity mockActivity;

    @Mock
    private ConnectivityManager mockConnectivityManager;

    @Mock
    private ImageView mockIconeWifi;

    @Mock
    private ReseauService.RappelReseau mockRappelReseau;

    @Mock
    private Network mockNetwork;

    @Mock
    private NetworkCapabilities mockCapabilities;

    private MockedStatic<Log> mockedLog;
    private MockedConstruction<NetworkRequest.Builder> mockedRequestBuilder;

    private ReseauService reseauService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        reseauService = new ReseauService();

        // 1. Mock du Log pour éviter les crashs sur Log.e()
        mockedLog = Mockito.mockStatic(Log.class);
        mockedLog.when(() -> Log.e(anyString(), anyString(), any(Throwable.class))).thenReturn(0);

        // 2. Mock du Builder de NetworkRequest (qui crashe sur la JVM pure)
        mockedRequestBuilder = Mockito.mockConstruction(NetworkRequest.Builder.class,
                (mockBuilder, context) -> {
                    when(mockBuilder.addCapability(anyInt())).thenReturn(mockBuilder);
                    when(mockBuilder.build()).thenReturn(mock(NetworkRequest.class));
                });

        // 3. Liaison du Service système
        when(mockActivity.getSystemService(Context.CONNECTIVITY_SERVICE)).thenReturn(mockConnectivityManager);

        // 4. Interception de runOnUiThread pour exécuter le Runnable IMMÉDIATEMENT
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            runnable.run();
            return null;
        }).when(mockActivity).runOnUiThread(any(Runnable.class));
    }

    @After
    public void tearDown() {
        mockedLog.close();
        mockedRequestBuilder.close();
    }

    // =========================================================================
    // TESTS D'INITIALISATION ET DE SURVEILLANCE
    // =========================================================================

    @Test
    public void demarrerSurveillance_InitialementConnecte() {
        // Préparation : Simule un réseau actif avec accès Internet
        when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
        when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
        when(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)).thenReturn(true);

        // Action
        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);

        // Vérification
        assertTrue(reseauService.estConnecte());
        verify(mockIconeWifi).setImageResource(R.drawable.ic_wifi_on);
        verify(mockConnectivityManager).registerNetworkCallback(any(NetworkRequest.class), any(ConnectivityManager.NetworkCallback.class));
    }

    @Test
    public void demarrerSurveillance_InitialementDeconnecte_ReseauNull() {
        // Préparation : Aucun réseau actif
        when(mockConnectivityManager.getActiveNetwork()).thenReturn(null);

        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);

        assertFalse(reseauService.estConnecte());
        verify(mockIconeWifi).setImageResource(R.drawable.ic_wifi_off);
    }

    @Test
    public void demarrerSurveillance_AppeleDeuxFois_DeregistreAncienCallback() {
        // Action
        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);

        // Deuxième appel : doit trigger arreterSurveillance() en interne
        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);

        verify(mockConnectivityManager).unregisterNetworkCallback(any(ConnectivityManager.NetworkCallback.class));
    }

    // =========================================================================
    // TESTS DES ÉVÉNEMENTS RÉSEAU (CALLBACKS)
    // =========================================================================

    @Test
    public void callbackOnAvailable_DeclencheRappelEtUI() {
        // 1. Initialisation déconnectée
        when(mockConnectivityManager.getActiveNetwork()).thenReturn(null);
        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);
        assertFalse(reseauService.estConnecte());

        // 2. Capture du Callback enregistré
        ArgumentCaptor<ConnectivityManager.NetworkCallback> captor = ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);
        verify(mockConnectivityManager).registerNetworkCallback(any(NetworkRequest.class), captor.capture());
        ConnectivityManager.NetworkCallback callback = captor.getValue();

        // 3. On simule le retour du réseau
        callback.onAvailable(mockNetwork);

        // 4. Vérifications
        assertTrue(reseauService.estConnecte());
        verify(mockIconeWifi).setImageResource(R.drawable.ic_wifi_on); // Icône MAJ
        verify(mockRappelReseau).onConnecte(); // Interface prévenue
    }

    @Test
    public void callbackOnLost_DeclencheRappelEtUI() {
        // 1. Initialisation connectée
        when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
        when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
        when(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)).thenReturn(true);
        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);

        // 2. Capture du Callback enregistré
        ArgumentCaptor<ConnectivityManager.NetworkCallback> captor = ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);
        verify(mockConnectivityManager).registerNetworkCallback(any(NetworkRequest.class), captor.capture());
        ConnectivityManager.NetworkCallback callback = captor.getValue();

        // 3. On simule la perte du réseau
        callback.onLost(mockNetwork);

        // 4. Vérifications
        assertFalse(reseauService.estConnecte());
        verify(mockIconeWifi).setImageResource(R.drawable.ic_wifi_off);
        verify(mockRappelReseau).onDeconnecte();
    }

    @Test
    public void callbackOnAvailable_IgnoreSiDejaConnecte() {
        // Initialement Connecté
        when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
        when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
        when(mockCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)).thenReturn(true);
        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);

        // Capture et simulation de l'événement (Toujours connecté)
        ArgumentCaptor<ConnectivityManager.NetworkCallback> captor = ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);
        verify(mockConnectivityManager).registerNetworkCallback(any(NetworkRequest.class), captor.capture());
        captor.getValue().onAvailable(mockNetwork);

        // Le rappel.onConnecte() ne doit PAS être appelé car l'état n'a pas changé
        verify(mockRappelReseau, never()).onConnecte();
    }

    // =========================================================================
    // TESTS D'ARRET ET DE GESTION D'ERREURS
    // =========================================================================

    @Test
    public void arreterSurveillance_DesinscritCorrectement() {
        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);
        reseauService.arreterSurveillance();

        verify(mockConnectivityManager).unregisterNetworkCallback(any(ConnectivityManager.NetworkCallback.class));
    }

    @Test
    public void arreterSurveillance_GereExceptionSansCrasher() {
        reseauService.demarrerSurveillance(mockActivity, mockIconeWifi, mockRappelReseau);

        // Force le ConnectivityManager à planter lors du désenregistrement
        doThrow(new IllegalArgumentException("Callback non enregistré"))
                .when(mockConnectivityManager).unregisterNetworkCallback(any(ConnectivityManager.NetworkCallback.class));

        // L'appel ne doit pas crasher grâce au try/catch
        reseauService.arreterSurveillance();
    }

    @Test
    public void appliquerEtatReseau_NePlantePasSiIconeNulle() {
        when(mockConnectivityManager.getActiveNetwork()).thenReturn(null);

        // On passe null pour l'ImageView
        reseauService.demarrerSurveillance(mockActivity, null, mockRappelReseau);

        assertFalse(reseauService.estConnecte());
        // Aucun crash, vérification validée
    }
}