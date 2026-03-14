package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.Uri;

import com.android.volley.Cache;
import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

public class CommandeTeleversementServiceTest {

    @Mock
    private Context context;

    @Mock
    private ApiService apiServiceMock;

    @Mock
    private PreferenceService preferenceServiceMock;

    @Mock
    private CommandeService commandeServiceMock;

    @Mock
    private ClientStockage clientStockageMock;

    @Mock
    private RequestQueue requestQueueMock;

    @Mock
    private Cache cacheMock;

    @Mock
    private CommandeTeleversementService.OnSyncListener listenerMock;

    private MockedStatic<Uri> mockedUriStatic;
    private MockedStatic<DateUtilitaire> mockedDateUtilitaire;

    private CommandeTeleversementService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        when(context.getApplicationContext()).thenReturn(context);

        service = new CommandeTeleversementService(context);

        injecterChampPrive("apiService", apiServiceMock);
        injecterChampPrive("preferenceService", preferenceServiceMock);
        injecterChampPrive("commandeService", commandeServiceMock);
        injecterChampPrive("clientStockage", clientStockageMock);
        injecterChampPrive("fileRequete", requestQueueMock);

        when(requestQueueMock.getCache()).thenReturn(cacheMock);

        when(preferenceServiceMock.getUrlCourante()).thenReturn("http://api.x");
        when(preferenceServiceMock.getToken()).thenReturn("TOK");
        when(apiServiceMock.nettoyerBaseUrl(anyString())).thenAnswer(
                i -> i.getArguments()[0]
        );

        mockedUriStatic = Mockito.mockStatic(Uri.class);
        configurerMockUri();

        mockedDateUtilitaire = Mockito.mockStatic(DateUtilitaire.class);
        mockedDateUtilitaire.when(DateUtilitaire::getMaintenantDate)
                .thenReturn("2026-02-10");
    }

    @After
    public void tearDown() {
        if (mockedUriStatic != null) mockedUriStatic.close();
        if (mockedDateUtilitaire != null) mockedDateUtilitaire.close();
    }

    @Test
    public void lancerSynchronisation_Termine_SiListeVide() {
        service.lancerSynchronisation(new ArrayList<>(), listenerMock);
        verify(listenerMock).onTermine(anyMap());
        verify(requestQueueMock, never()).add(any());
    }

    @Test
    public void lancerSynchronisation_Termine_SiListeNull() {
        service.lancerSynchronisation(null, listenerMock);
        verify(listenerMock).onTermine(anyMap());
        verify(requestQueueMock, never()).add(any());
    }

    @Test
    public void synchronisation_SuccesComplet() throws Exception {
        List<Commande> cmds = new ArrayList<>();
        Commande c = creerCommandeTest();
        cmds.add(c);

        preparerMockSocidLocal(c.getNomClient(), "SOCID_123");

        service.lancerSynchronisation(cmds, listenerMock);

        ArgumentCaptor<StringRequest> capReq1 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock).add(capReq1.capture());
        livrerReponseVolley(capReq1.getValue(), "1001");

        ArgumentCaptor<StringRequest> capReq2 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock, times(2)).add(capReq2.capture());
        livrerReponseVolley(capReq2.getValue(), "{}");

        verify(commandeServiceMock).supprimerCommande(c);
        verify(listenerMock).onProgress(1, 1);
        verify(listenerMock).onTermine(anyMap());

        String corpsJsonNative = new String(capReq1.getValue().getBody());
        assertTrue(corpsJsonNative.contains("SOCID_123"));
    }

    @Test
    public void synchronisation_ErreurClientInexistant_ParCode404()
            throws Exception {
        List<Commande> cmds = new ArrayList<>();
        cmds.add(creerCommandeTest());

        service.lancerSynchronisation(cmds, listenerMock);

        ArgumentCaptor<StringRequest> capReq1 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock).add(capReq1.capture());

        VolleyError err404 = creerErreurReseau(404, "");
        livrerErreurVolley(capReq1.getValue(), err404);

        verify(listenerMock).onClientInexistant(any(), any());
    }

    @Test
    public void synchronisation_ErreurClientInexistant_ParTexte()
            throws Exception {
        List<Commande> cmds = new ArrayList<>();
        cmds.add(creerCommandeTest());

        doAnswer(inv -> {
            Runnable r = inv.getArgument(1);
            r.run();
            return null;
        }).when(listenerMock).onClientInexistant(any(), any());

        service.lancerSynchronisation(cmds, listenerMock);

        ArgumentCaptor<StringRequest> capReq1 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock).add(capReq1.capture());

        VolleyError errSocid = creerErreurReseau(400, "socid not found");
        livrerErreurVolley(capReq1.getValue(), errSocid);

        verify(listenerMock).onTermine(anyMap());
    }

    @Test
    public void synchronisation_ErreurNative_Classique() throws Exception {
        List<Commande> cmds = new ArrayList<>();
        cmds.add(creerCommandeTest());

        when(apiServiceMock.messageLisibleVolley(anyString(), any()))
                .thenReturn("Erreur Serveur 500");

        service.lancerSynchronisation(cmds, listenerMock);

        ArgumentCaptor<StringRequest> capReq1 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock).add(capReq1.capture());

        VolleyError err500 = creerErreurReseau(500, "Error");
        livrerErreurVolley(capReq1.getValue(), err500);

        ArgumentCaptor<Map<Commande, String>> mapCap = ArgumentCaptor.forClass(
                Map.class
        );
        verify(listenerMock).onTermine(mapCap.capture());

        Map<Commande, String> erreurs = mapCap.getValue();
        assertEquals(1, erreurs.size());
        assertTrue(erreurs.values().iterator().next().contains("500"));
    }

    @Test
    public void traiterReponseNative_EchecRegex() throws Exception {
        List<Commande> cmds = new ArrayList<>();
        cmds.add(creerCommandeTest());

        service.lancerSynchronisation(cmds, listenerMock);

        ArgumentCaptor<StringRequest> capReq1 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock).add(capReq1.capture());

        livrerReponseVolley(capReq1.getValue(), "Aucun ID ici");

        ArgumentCaptor<Map<Commande, String>> mapCap = ArgumentCaptor.forClass(
                Map.class
        );
        verify(listenerMock).onTermine(mapCap.capture());
        assertEquals(1, mapCap.getValue().size());
    }

    @Test
    public void synchronisation_ErreurCustom() throws Exception {
        List<Commande> cmds = new ArrayList<>();
        cmds.add(creerCommandeTest());

        when(apiServiceMock.messageLisibleVolley(anyString(), any()))
                .thenReturn("Erreur Ligne");

        service.lancerSynchronisation(cmds, listenerMock);

        ArgumentCaptor<StringRequest> capReq1 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock).add(capReq1.capture());
        livrerReponseVolley(capReq1.getValue(), "1001");

        ArgumentCaptor<StringRequest> capReq2 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock, times(2)).add(capReq2.capture());

        livrerErreurVolley(capReq2.getValue(), new VolleyError());

        verify(commandeServiceMock, never()).supprimerCommande(any());

        ArgumentCaptor<Map<Commande, String>> mapCap = ArgumentCaptor.forClass(
                Map.class
        );
        verify(listenerMock).onTermine(mapCap.capture());
        assertEquals(1, mapCap.getValue().size());
    }

    @Test
    public void resoudreSocid_ExceptionAttrapee() throws Exception {
        List<Commande> cmds = new ArrayList<>();
        Commande c = creerCommandeTest();
        c.setIdClient("ID_BASE");
        cmds.add(c);

        when(clientStockageMock.recupererListeImportee())
                .thenThrow(new JSONException("Erreur JSON"));

        service.lancerSynchronisation(cmds, listenerMock);

        ArgumentCaptor<StringRequest> capReq1 = ArgumentCaptor.forClass(
                StringRequest.class
        );
        verify(requestQueueMock).add(capReq1.capture());

        String corpsJsonNative = new String(capReq1.getValue().getBody());
        assertTrue(corpsJsonNative.contains("ID_BASE"));
    }

    private Commande creerCommandeTest() {
        Commande c = new Commande();
        c.setNomClient("MonClientTest");
        c.setIdClient("CLI123");

        Article a1 = new Article();
        a1.setId("ART1");
        a1.setRef("REF1");
        a1.setTvaTx("20");
        a1.setPrixHT("10.0");

        LigneCommande l1 = new LigneCommande(a1, 2, 0);

        List<LigneCommande> lignes = new ArrayList<>();
        lignes.add(l1);
        c.setLignes(lignes);

        return c;
    }

    private void preparerMockSocidLocal(String nomClient, String socidAttendu)
            throws Exception {
        List<Client> importes = new ArrayList<>();
        Client cli = new Client();
        cli.setNom(nomClient);
        cli.setId(socidAttendu);
        importes.add(cli);
        when(clientStockageMock.recupererListeImportee()).thenReturn(importes);
    }

    private void injecterChampPrive(String nomChamp, Object valeur)
            throws Exception {
        Field field = CommandeTeleversementService.class
                .getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(service, valeur);
    }

    private void configurerMockUri() {
        Uri mockUri = mock(Uri.class);
        Uri.Builder mockBuilder = mock(Uri.Builder.class);

        mockedUriStatic.when(() -> Uri.parse(anyString())).thenReturn(mockUri);
        when(mockUri.buildUpon()).thenReturn(mockBuilder);
        when(mockBuilder.appendEncodedPath(anyString()))
                .thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockUri);
        when(mockUri.toString()).thenReturn("http://mock-url.com");
    }

    private void livrerReponseVolley(StringRequest request, String response)
            throws Exception {
        Method method = Request.class.getDeclaredMethod(
                "deliverResponse", Object.class
        );
        method.setAccessible(true);
        method.invoke(request, response);
    }

    private void livrerErreurVolley(StringRequest request, VolleyError error)
            throws Exception {
        Method method = Request.class.getDeclaredMethod(
                "deliverError", VolleyError.class
        );
        method.setAccessible(true);
        method.invoke(request, error);
    }

    private VolleyError creerErreurReseau(int status, String bodyText) {
        byte[] data = bodyText.getBytes(StandardCharsets.UTF_8);
        NetworkResponse resp = new NetworkResponse(
                status, data, false, 0, Collections.emptyList()
        );
        return new VolleyError(resp);
    }
}