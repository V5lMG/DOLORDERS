/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * SyncServiceTest.java
 */
package fr.dolorders;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import java.util.List;

import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.ApiService;
import fr.dolorders.modele.service.SyncService;
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.StockageSession;

/**
 * Tests unitaires pour SyncService.
 * Correctif : Gestion de l'erasure générique Volley et des exceptions checkées.
 */
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class SyncServiceTest {

    // --- DÉPENDANCES MOCKÉES ---
    @Mock private Context context;
    @Mock private ClientStockage clientStockage;
    @Mock private ArticleStockage articleStockage;
    @Mock private StockageSession stockageSession;
    @Mock private ApiService apiService;
    @Mock private RequestQueue requestQueue;
    @Mock private Response.Listener<String> successListener;
    @Mock private Response.ErrorListener errorListener;

    // --- SUJET DU TEST ---
    private SyncService syncService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // 1. Instanciation avec injection constructeur
        syncService = new SyncService(context, clientStockage, articleStockage, stockageSession);

        // 2. Injection des champs privés via Robolectric
        ReflectionHelpers.setField(syncService, "apiService", apiService);
        ReflectionHelpers.setField(syncService, "fileRequete", requestQueue);

        // 3. Comportement par défaut
        configurerComportementApiParDefaut();
    }

    // =============================================================================================
    // TESTS : GUARD CLAUSES (Paramètres invalides)
    // =============================================================================================

    @Test
    public void synchroniserClients_DoitEchouer_QuandTokenNull() {
        // Arrange
        when(stockageSession.recupererTokenSecurise()).thenReturn(null);
        when(stockageSession.recupererUrl()).thenReturn("http://valid.url");

        // Act
        syncService.synchroniserClients(successListener, errorListener);

        // Assert
        verify(apiService).afficherToast(anyString());
        verify(requestQueue, never()).add(any());
    }

    @Test
    public void synchroniserClients_DoitEchouer_QuandUrlNull() {
        // Arrange
        when(stockageSession.recupererTokenSecurise()).thenReturn("TOKEN");
        when(stockageSession.recupererUrl()).thenReturn(null);

        // Act
        syncService.synchroniserClients(successListener, errorListener);

        // Assert
        verify(apiService).afficherToast(anyString());
        verify(requestQueue, never()).add(any());
    }

    // =============================================================================================
    // TESTS : FLUX CLIENTS
    // =============================================================================================

    @Test
    public void synchroniserClients_Succes_DoitSauvegarderUniquementClientsValides() throws Exception {
        // Arrange
        simulerSessionValide();

        // Act
        syncService.synchroniserClients(successListener, errorListener);

        // Capture
        JsonArrayRequest request = capturerRequeteEnvoyee();

        // Simulation Réponse JSON
        JSONArray jsonResponse = new JSONArray();
        jsonResponse.put(creerJsonClient("1", "Client Ok"));
        jsonResponse.put(creerJsonClient("2", "")); // Nom vide -> Ignoré

        // APPEL ROBOLECTRIC CORRIGÉ : On force le type Object pour matcher deliverResponse(T)
        ReflectionHelpers.callInstanceMethod(
                request,
                "deliverResponse",
                ClassParameter.from(Object.class, jsonResponse)
        );

        // Assert
        ArgumentCaptor<List<Client>> captorListe = ArgumentCaptor.forClass(List.class);
        verify(clientStockage).sauvegarderClientsImportes(captorListe.capture());

        List<Client> resultats = captorListe.getValue();
        assertEquals("Seul le client valide doit être sauvegardé", 1, resultats.size());
        assertEquals("Client Ok", resultats.get(0).getNom());

        verify(successListener).onResponse(anyString());
    }

    // =============================================================================================
    // TESTS : FLUX ARTICLES
    // =============================================================================================

    @Test
    public void synchroniserArticles_Succes_DoitSauvegarderArticlesEtMapperChamps() throws Exception {
        // Arrange
        simulerSessionValide();

        // Act
        syncService.synchroniserArticles(successListener, errorListener);

        // Capture
        JsonArrayRequest request = capturerRequeteEnvoyee();

        // Simulation Réponse JSON
        JSONArray jsonResponse = new JSONArray();
        JSONObject articleJson = new JSONObject();
        articleJson.put("id", "100");
        articleJson.put("ref", "REF001");
        articleJson.put("label", "Produit Test");
        articleJson.put("price", "50.0");   // Mapping vers prixHT
        articleJson.put("tva_tx", "20.0");  // Mapping vers tvaTx
        jsonResponse.put(articleJson);

        // APPEL ROBOLECTRIC CORRIGÉ
        ReflectionHelpers.callInstanceMethod(
                request,
                "deliverResponse",
                ClassParameter.from(Object.class, jsonResponse)
        );

        // Assert
        ArgumentCaptor<List<Article>> captorListe = ArgumentCaptor.forClass(List.class);
        verify(articleStockage).sauvegarderArticlesImportes(captorListe.capture());

        List<Article> resultats = captorListe.getValue();
        assertEquals(1, resultats.size());

        Article art = resultats.get(0);
        assertEquals("REF001", art.getRef());
        assertEquals("50.0", art.getPrixHT());
        assertEquals("20.0", art.getTvaTx());
    }

    @Test
    public void synchroniserArticles_ErreurReseau_DoitDeclencherListenerErreur() throws Exception {
        // Arrange
        simulerSessionValide();
        syncService.synchroniserArticles(successListener, errorListener);
        JsonArrayRequest request = capturerRequeteEnvoyee();

        // Act
        VolleyError erreurVolley = new VolleyError("Timeout");
        request.deliverError(erreurVolley);

        // Assert
        verify(errorListener).onErrorResponse(erreurVolley);

        // CORRECTION: 'throws Exception' sur la méthode @Test permet de gérer
        // l'exception potentielle de sauvegarderArticlesImportes ici.
        verify(articleStockage, never()).sauvegarderArticlesImportes(any());
    }

    // =============================================================================================
    // HELPERS
    // =============================================================================================

    private void configurerComportementApiParDefaut() {
        when(apiService.nettoyerBaseUrl(anyString())).thenAnswer(i -> i.getArgument(0));
        doNothing().when(apiService).afficherToast(anyString());
    }

    private void simulerSessionValide() {
        when(stockageSession.recupererTokenSecurise()).thenReturn("TOKEN_VALID");
        when(stockageSession.recupererUrl()).thenReturn("https://api.dolibarr.com");
    }

    private JsonArrayRequest capturerRequeteEnvoyee() {
        ArgumentCaptor<JsonArrayRequest> captor = ArgumentCaptor.forClass(JsonArrayRequest.class);
        verify(requestQueue).add(captor.capture());
        return captor.getValue();
    }

    private JSONObject creerJsonClient(String id, String nom) throws Exception {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("name", nom);
        return obj;
    }
}