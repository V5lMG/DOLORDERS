/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * SyncServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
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
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.SessionStockage;

/**
 * Tests unitaires pour la classe SyncService.
 *
 * <p>Ce test vérifie :
 * <ul>
 * <li>Les clauses de garde (paramètres manquants).</li>
 * <li>Le filtrage métier des données reçues (ex: ignorer les clients sans nom).</li>
 * <li>Le mapping correct des champs JSON vers les objets Java.</li>
 * <li>La gestion des erreurs réseau via les listeners.</li>
 * </ul>
 *
 * Utilise Robolectric pour simuler le framework Android et Mockito pour isoler les dépendances.
 */
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE , sdk = 33)
public class TelechargementServiceTest {

    @Mock private Context context;
    @Mock private ClientStockage clientStockage;
    @Mock private ArticleStockage articleStockage;
    @Mock private SessionStockage stockageSession;
    @Mock private ApiService apiService;
    @Mock private RequestQueue requestQueue;

    @Mock private Response.Listener<String> successListener;
    @Mock private Response.ErrorListener errorListener;

    private TelechargementService telechargementService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Initialisation du service avec les mocks
        telechargementService = new TelechargementService(context, clientStockage, articleStockage, stockageSession);

        // Injection de dépendances privées via ReflectionHelpers
        // Nécessaire car 'apiService' et 'fileRequete' n'ont pas de setters publics ou de constructeur dédié
        ReflectionHelpers.setField(telechargementService, "apiService", apiService);
        ReflectionHelpers.setField(telechargementService, "fileRequete", requestQueue);

        // --- CORRECTIF CRITIQUE ---
        // Par défaut, un Mock renvoie "null" pour les méthodes qui retournent un objet.
        // Ici, on force le mock à renvoyer l'argument qu'il reçoit (identity function).
        // Sans cela, "apiService.nettoyerBaseUrl(url)" renvoie null et provoque un crash dans Uri.parse().
        when(apiService.nettoyerBaseUrl(anyString())).thenAnswer(i -> i.getArgument(0));
    }

    // =============================================================================================
    // TESTS : GUARD CLAUSES (Validation des prérequis)
    // =============================================================================================

    /**
     * Vérifie que la synchronisation s'arrête immédiatement si le Token d'authentification est absent.
     * Doit afficher un Toast d'erreur et ne pas envoyer de requête.
     */
    @Test
    public void synchroniserClients_DoitEchouer_QuandTokenNull() {
        // Arrange
        when(stockageSession.recupererTokenSecurise()).thenReturn(null);
        when(stockageSession.recupererUrl()).thenReturn("http://valid.url");

        // Act
        telechargementService.synchroniserClients(successListener, errorListener);

        // Assert
        verify(apiService).afficherToast(anyInt()); // Vérifie l'appel UI
        verify(requestQueue, never()).add(any());   // Vérifie qu'aucune requête réseau n'est partie
    }

    /**
     * Vérifie que la synchronisation s'arrête si l'URL de l'API n'est pas configurée.
     */
    @Test
    public void synchroniserClients_DoitEchouer_QuandUrlNull() {
        // Arrange
        when(stockageSession.recupererTokenSecurise()).thenReturn("TOKEN");
        when(stockageSession.recupererUrl()).thenReturn(null);

        // Act
        telechargementService.synchroniserClients(successListener, errorListener);

        // Assert
        verify(apiService).afficherToast(anyInt());
        verify(requestQueue, never()).add(any());
    }

    // =============================================================================================
    // TESTS : FLUX MÉTIER CLIENTS
    // =============================================================================================

    /**
     * Teste le scénario nominal de réception des clients avec filtrage.
     * Le service doit ignorer les clients dont le nom est vide.
     */
    @Test
    public void synchroniserClients_Succes_DoitSauvegarderUniquementClientsValides() throws Exception {
        // Arrange : Simuler une session active
        simulerSessionValide();

        // Act : Lancer la sync
        telechargementService.synchroniserClients(successListener, errorListener);

        // Simulation Réseau (Volley)
        // On capture la requête qui a été mise dans la file d'attente
        JsonArrayRequest request = capturerRequeteEnvoyee();

        // On prépare une réponse JSON simulée (1 valide, 1 invalide)
        JSONArray jsonResponse = new JSONArray();
        jsonResponse.put(creerJsonClient("1", "Client Ok"));
        jsonResponse.put(creerJsonClient("2", "")); // Cas limite : Nom vide -> Doit être ignoré

        // On force la livraison de la réponse (callback onResponse) via Reflection
        ReflectionHelpers.callInstanceMethod(
                request,
                "deliverResponse",
                ClassParameter.from(Object.class, jsonResponse)
        );

        // Assert : Vérification du stockage
        ArgumentCaptor<List<Client>> captorListe = ArgumentCaptor.forClass(List.class);
        verify(clientStockage).sauvegarderClientsImportes(captorListe.capture());

        List<Client> resultats = captorListe.getValue();
        assertEquals("Seul le client valide doit être sauvegardé", 1, resultats.size());
        assertEquals("Client Ok", resultats.get(0).getNom());

        // Vérifier que le listener de succès UI est bien notifié
        verify(successListener).onResponse(anyString());
    }

    // =============================================================================================
    // TESTS : FLUX MÉTIER ARTICLES
    // =============================================================================================

    /**
     * Vérifie le mapping des données JSON vers l'objet Article.
     * S'assure que les clés spécifiques (ex: "price", "tva_tx") sont bien affectées aux bons champs Java.
     */
    @Test
    public void synchroniserArticles_Succes_DoitSauvegarderArticlesEtMapperChamps() throws Exception {
        simulerSessionValide();

        telechargementService.synchroniserArticles(successListener, errorListener);

        JsonArrayRequest request = capturerRequeteEnvoyee();

        // Construction manuelle du JSON reçu de l'API
        JSONArray jsonResponse = new JSONArray();
        JSONObject articleJson = new JSONObject();
        articleJson.put("id", "100");
        articleJson.put("ref", "REF001");
        articleJson.put("label", "Produit Test");
        articleJson.put("price", "50.0");   // Mapping critique : price -> prixHT
        articleJson.put("tva_tx", "20.0");  // Mapping critique : tva_tx -> tvaTx
        jsonResponse.put(articleJson);

        // Simulation de la réponse serveur
        ReflectionHelpers.callInstanceMethod(
                request,
                "deliverResponse",
                ClassParameter.from(Object.class, jsonResponse)
        );

        // Vérification des valeurs stockées
        ArgumentCaptor<List<Article>> captorListe = ArgumentCaptor.forClass(List.class);
        verify(articleStockage).sauvegarderArticlesImportes(captorListe.capture());

        List<Article> resultats = captorListe.getValue();
        assertEquals(1, resultats.size());

        Article art = resultats.get(0);
        assertEquals("REF001", art.getRef());
        assertEquals("Le prix doit être correctement mappé", "50.0", art.getPrixHT());
        assertEquals("La TVA doit être correctement mappée", "20.0", art.getTvaTx());
    }

    /**
     * Vérifie le comportement en cas d'échec réseau (Timeout, 404, etc.).
     * Aucune sauvegarde ne doit être faite et l'erreur doit être remontée.
     */
    @Test
    public void synchroniserArticles_ErreurReseau_DoitDeclencherListenerErreur() throws Exception {
        simulerSessionValide();
        telechargementService.synchroniserArticles(successListener, errorListener);
        JsonArrayRequest request = capturerRequeteEnvoyee();

        // Simulation d'une erreur Volley
        VolleyError erreurVolley = new VolleyError("Timeout");
        request.deliverError(erreurVolley);

        // Vérification
        verify(errorListener).onErrorResponse(erreurVolley);
        verify(articleStockage, never()).sauvegarderArticlesImportes(any());
    }

    // =============================================================================================
    // HELPERS (Méthodes utilitaires pour alléger les tests)
    // =============================================================================================

    /** Configure les mocks pour simuler une session utilisateur valide (Token + URL présents). */
    private void simulerSessionValide() {
        when(stockageSession.recupererTokenSecurise()).thenReturn("TOKEN_VALID");
        when(stockageSession.recupererUrl()).thenReturn("https://api.dolibarr.com");
    }

    /**
     * Capture la requête JsonArrayRequest envoyée à la RequestQueue.
     * Permet ensuite de manipuler cette requête pour simuler une réponse serveur.
     */
    private JsonArrayRequest capturerRequeteEnvoyee() {
        ArgumentCaptor<JsonArrayRequest> captor = ArgumentCaptor.forClass(JsonArrayRequest.class);
        verify(requestQueue).add(captor.capture());
        return captor.getValue();
    }

    /** Helper pour construire rapidement un objet JSON Client. */
    private JSONObject creerJsonClient(String id, String nom) throws Exception {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("name", nom);
        return obj;
    }
}