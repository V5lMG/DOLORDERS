package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.Uri;

import com.android.volley.Cache;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.stockage.ClientStockage;

public class ClientTeleversementServiceTest {

    @Mock
    private Context context;

    @Mock
    private ApiService apiServiceMock;

    @Mock
    private PreferenceService preferenceServiceMock;

    @Mock
    private ClientService clientServiceMock;

    @Mock
    private ClientStockage clientStockageMock;

    @Mock
    private RequestQueue requestQueueMock;

    @Mock
    private Cache cacheMock;

    @Mock
    private ClientTeleversementService.OnSyncListener syncListenerMock;

    private MockedStatic<Uri> mockedUriStatic;

    private ClientTeleversementService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        when(context.getApplicationContext()).thenReturn(context);

        service = new ClientTeleversementService(context);

        injecterChampPrive("apiService", apiServiceMock);
        injecterChampPrive("preferenceService", preferenceServiceMock);
        injecterChampPrive("clientService", clientServiceMock);
        injecterChampPrive("clientStockage", clientStockageMock);
        injecterChampPrive("fileRequete", requestQueueMock);

        when(requestQueueMock.getCache()).thenReturn(cacheMock);

        when(preferenceServiceMock.getUrlCourante()).thenReturn("http://api.test");
        when(preferenceServiceMock.getToken()).thenReturn("TOKEN123");
        when(apiServiceMock.nettoyerBaseUrl(anyString())).thenAnswer(i -> i.getArguments()[0]);

        mockedUriStatic = Mockito.mockStatic(Uri.class);
        configurerMockUri();
    }

    @After
    public void tearDown() {
        if (mockedUriStatic != null) {
            mockedUriStatic.close();
        }
    }

    @Test
    public void lancerSynchronisation_TermineImmediatement_SiListeVide() {
        service.lancerSynchronisation(new ArrayList<>(), syncListenerMock);

        verify(syncListenerMock).onTermine(Collections.emptyList());
        verify(requestQueueMock, never()).add(any(Request.class));
    }

    @Test
    public void lancerSynchronisation_TermineImmediatement_SiListeNull() {
        service.lancerSynchronisation(null, syncListenerMock);

        verify(syncListenerMock).onTermine(Collections.emptyList());
        verify(requestQueueMock, never()).add(any(Request.class));
    }

    @Test
    public void synchronisation_SuccesComplet_Etape1EtEtape2() throws Exception {
        List<Client> clients = new ArrayList<>();
        Client c = creerClientTest("C1", "Entreprise A");
        clients.add(c);

        when(clientStockageMock.recupererListeImportee()).thenReturn(new ArrayList<>());

        service.lancerSynchronisation(clients, syncListenerMock);

        ArgumentCaptor<StringRequest> captorEtape1 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock).add(captorEtape1.capture());

        livrerReponseVolleyString(captorEtape1.getValue(), "99");

        ArgumentCaptor<StringRequest> captorEtape2 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock, times(2)).add(captorEtape2.capture());

        livrerReponseVolleyString(captorEtape2.getValue(), "{\"success\":true}");

        verify(clientServiceMock).supprimerClientParId("C1");

        verify(clientStockageMock).sauvegarderClientsImportes(any());

        verify(syncListenerMock).onProgress(1, 1);
        verify(syncListenerMock).onTermine(Collections.emptyList());

        assertEquals("99", c.getId());
    }

    @Test
    public void synchronisation_ErreurEtape1_CreationTiersDolibarr() throws Exception {
        List<Client> clients = new ArrayList<>();
        clients.add(creerClientTest("C1", "Entreprise A"));

        when(apiServiceMock.messageLisibleVolley(anyString(), any()))
                .thenReturn("Détail Erreur API");

        service.lancerSynchronisation(clients, syncListenerMock);

        ArgumentCaptor<StringRequest> captorEtape1 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock).add(captorEtape1.capture());

        livrerErreurVolleyString(captorEtape1.getValue(), new VolleyError());

        verify(requestQueueMock, times(1)).add(any()); // Pas d'étape 2
        verify(clientServiceMock, never()).supprimerClientParId(anyString());
        verify(syncListenerMock).onProgress(1, 1);

        ArgumentCaptor<List<String>> erreursCaptor = ArgumentCaptor.forClass(List.class);
        verify(syncListenerMock).onTermine(erreursCaptor.capture());

        List<String> erreurs = erreursCaptor.getValue();
        assertEquals(1, erreurs.size());
        assertTrue(erreurs.get(0).contains("Impossible de créer le client"));
        assertTrue(erreurs.get(0).contains("Détail Erreur API"));
    }

    @Test
    public void synchronisation_ErreurEtape1_FormatIdInvalide() throws Exception {
        List<Client> clients = new ArrayList<>();
        clients.add(creerClientTest("C1", "Entreprise A"));

        service.lancerSynchronisation(clients, syncListenerMock);

        ArgumentCaptor<StringRequest> captorEtape1 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock).add(captorEtape1.capture());

        // Simule Dolibarr qui renvoie du HTML au lieu d'un ID entier
        livrerReponseVolleyString(captorEtape1.getValue(), "<html>Erreur fatale</html>");

        ArgumentCaptor<List<String>> erreursCaptor = ArgumentCaptor.forClass(List.class);
        verify(syncListenerMock).onTermine(erreursCaptor.capture());

        List<String> erreurs = erreursCaptor.getValue();
        assertEquals(1, erreurs.size());
        assertTrue(erreurs.get(0).contains("Impossible de créer"));
    }

    @Test
    public void synchronisation_ErreurEtape2_InsertionDolOrders() throws Exception {
        List<Client> clients = new ArrayList<>();
        clients.add(creerClientTest("C1", "Entreprise A"));

        when(apiServiceMock.messageLisibleVolley(anyString(), any()))
                .thenReturn("Erreur DolOrders");

        service.lancerSynchronisation(clients, syncListenerMock);

        ArgumentCaptor<StringRequest> captorEtape1 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock).add(captorEtape1.capture());
        livrerReponseVolleyString(captorEtape1.getValue(), "99");

        ArgumentCaptor<StringRequest> captorEtape2 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock, times(2)).add(captorEtape2.capture());

        livrerErreurVolleyString(captorEtape2.getValue(), new VolleyError());

        verify(clientServiceMock, never()).supprimerClientParId(anyString());

        ArgumentCaptor<List<String>> erreursCaptor = ArgumentCaptor.forClass(List.class);
        verify(syncListenerMock).onTermine(erreursCaptor.capture());

        List<String> erreurs = erreursCaptor.getValue();
        assertEquals(1, erreurs.size());
        assertTrue(erreurs.get(0).contains("Erreur sur Entreprise A"));
        assertTrue(erreurs.get(0).contains("Erreur DolOrders"));
    }

    @Test
    public void basculerVersClientImporte_ExceptionAttrapeeEtGeree() throws Exception {
        List<Client> clients = new ArrayList<>();
        clients.add(creerClientTest("C1", "Entreprise A"));

        // Force une erreur de lecture du fichier pour tester le catch
        when(clientStockageMock.recupererListeImportee()).thenThrow(new IOException("Err"));

        service.lancerSynchronisation(clients, syncListenerMock);

        ArgumentCaptor<StringRequest> captorEtape1 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock).add(captorEtape1.capture());
        livrerReponseVolleyString(captorEtape1.getValue(), "99");

        ArgumentCaptor<StringRequest> captorEtape2 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock, times(2)).add(captorEtape2.capture());
        livrerReponseVolleyString(captorEtape2.getValue(), "{\"success\":true}");

        // Le catch a absorbé l'erreur, la synchro continue normalement
        verify(clientServiceMock).supprimerClientParId(anyString());
        verify(syncListenerMock).onTermine(Collections.emptyList());
    }

    @Test
    public void basculerVersClientImporte_IgnoreDoublon() throws Exception {
        List<Client> clients = new ArrayList<>();
        Client c = creerClientTest("C1", "Entreprise A");
        clients.add(c);

        List<Client> importesExistants = new ArrayList<>();
        Client importe = new Client();
        importe.setId("99"); // ID que le client va prendre après l'étape 1
        importesExistants.add(importe);

        when(clientStockageMock.recupererListeImportee()).thenReturn(importesExistants);

        service.lancerSynchronisation(clients, syncListenerMock);

        ArgumentCaptor<StringRequest> captorEtape1 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock).add(captorEtape1.capture());
        livrerReponseVolleyString(captorEtape1.getValue(), "99");

        ArgumentCaptor<StringRequest> captorEtape2 = ArgumentCaptor.forClass(StringRequest.class);
        verify(requestQueueMock, times(2)).add(captorEtape2.capture());
        livrerReponseVolleyString(captorEtape2.getValue(), "{}");

        // On vérifie que la sauvegarde n'a pas été appelée car le client y était déjà
        verify(clientStockageMock, never()).sauvegarderClientsImportes(any());
        verify(syncListenerMock).onTermine(Collections.emptyList());
    }

    private Client creerClientTest(String id, String nom) {
        Client c = new Client();
        c.setId(id);
        c.setNom(nom);
        c.setFkUserSaisie(42);
        c.setCommercialName("Admin");
        c.setAdresse("1 Rue Test");
        c.setCodePostal("75000");
        c.setVille("Paris");
        c.setTelephone("0102030405");
        c.setMail("test@test.com");
        return c;
    }

    private void injecterChampPrive(String nomChamp, Object valeur) throws Exception {
        Field field = ClientTeleversementService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(service, valeur);
    }

    private void configurerMockUri() {
        Uri mockUri = mock(Uri.class);
        Uri.Builder mockBuilder = mock(Uri.Builder.class);

        mockedUriStatic.when(() -> Uri.parse(anyString())).thenReturn(mockUri);
        when(mockUri.buildUpon()).thenReturn(mockBuilder);
        when(mockBuilder.appendEncodedPath(anyString())).thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockUri);
        when(mockUri.toString()).thenReturn("http://mock-url.com");
    }

    private void livrerReponseVolleyString(StringRequest request, String response) throws Exception {
        Method method = Request.class.getDeclaredMethod("deliverResponse", Object.class);
        method.setAccessible(true);
        method.invoke(request, response);
    }

    private void livrerErreurVolleyString(StringRequest request, VolleyError error) throws Exception {
        Method method = Request.class.getDeclaredMethod("deliverError", VolleyError.class);
        method.setAccessible(true);
        method.invoke(request, error);
    }
}