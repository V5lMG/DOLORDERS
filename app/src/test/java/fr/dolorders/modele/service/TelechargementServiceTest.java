/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * TelechargementServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.JsonReader;
import android.util.JsonToken;
import android.util.Log;

import com.android.volley.Response;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.SessionStockage;

/**
 * Tests unitaires purs (JVM) pour TelechargementService.
 * Gère le multithreading, les mocks statiques du framework Android,
 * et le parsing JSON via réflexion pour une couverture complète.
 */
public class TelechargementServiceTest {

    @Mock
    private Context mockContext;
    @Mock
    private ClientStockage mockClientStockage;
    @Mock
    private ArticleStockage mockArticleStockage;
    @Mock
    private SessionStockage mockSessionStockage;
    @Mock
    private Response.Listener<String> mockSuccessListener;
    @Mock
    private Response.ErrorListener mockErrorListener;

    // Services internes
    private NotificationService mockNotificationService;
    private ApiService mockApiService;

    // Mocks statiques
    private MockedConstruction<NotificationService> notifConstruction;
    private MockedConstruction<ApiService> apiConstruction;
    private MockedStatic<Looper> mockedLooper;
    private MockedStatic<Log> mockedLog;
    private MockedStatic<Uri> mockedUri;

    private TelechargementService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        mockedLooper = Mockito.mockStatic(Looper.class);
        mockedLooper.when(Looper::getMainLooper).thenReturn(mock(Looper.class));

        mockedLog = Mockito.mockStatic(Log.class);
        mockedLog.when(() -> Log.e(anyString(), anyString(), any(Throwable.class))).thenReturn(0);

        notifConstruction = Mockito.mockConstruction(NotificationService.class, (mock, ctx) -> mockNotificationService = mock);
        apiConstruction = Mockito.mockConstruction(ApiService.class, (mock, ctx) -> mockApiService = mock);

        service = new TelechargementService(mockContext, mockClientStockage, mockArticleStockage, mockSessionStockage);

        // Handler UI Mocké pour exécution immédiate
        Handler mockHandler = mock(Handler.class);
        doAnswer(invocation -> {
            Runnable r = invocation.getArgument(0);
            r.run();
            return true;
        }).when(mockHandler).post(any(Runnable.class));
        injecterChampPrive(service, "uiHandler", mockHandler);

        configurerMockUri();
    }

    @After
    public void tearDown() {
        mockedLooper.close();
        mockedLog.close();
        mockedUri.close();
        notifConstruction.close();
        apiConstruction.close();
    }

    // =========================================================================
    // TESTS CLIENTS (synchroniserClients)
    // =========================================================================

    @Test
    public void synchroniserClients_StopSiUrlOuTokenNull() {
        when(mockSessionStockage.recupererTokenSecurise()).thenReturn(null);
        when(mockSessionStockage.recupererUrl()).thenReturn(null);

        service.synchroniserClients(mockSuccessListener, mockErrorListener);

        verify(mockNotificationService).afficherToast(R.string.tel_msg_erreur_url);
        verify(mockSuccessListener, Mockito.never()).onResponse(anyString());
    }

    @Test
    public void synchroniserClients_GereExceptionReseauEtRetourneSurUI() {
        when(mockSessionStockage.recupererTokenSecurise()).thenReturn("TOKEN");
        when(mockSessionStockage.recupererUrl()).thenReturn("http://api.dolibarr.com");
        when(mockApiService.nettoyerBaseUrl(anyString())).thenReturn("http://api.dolibarr.com");

        service.synchroniserClients(mockSuccessListener, mockErrorListener);

        verify(mockNotificationService, timeout(2000)).afficherToast(R.string.tel_msg_erreur_ecriture);
        verify(mockErrorListener, timeout(2000)).onErrorResponse(any());
    }

    @Test
    public void synchroniserClients_ListenersPeuventEtreNullsSansCrasher() {
        when(mockSessionStockage.recupererTokenSecurise()).thenReturn("TOKEN");
        when(mockSessionStockage.recupererUrl()).thenReturn("http://api.dolibarr.com");

        // LIGNE MANQUANTE AJOUTÉE ICI :
        when(mockApiService.nettoyerBaseUrl(anyString())).thenReturn("http://api.dolibarr.com");

        // Action avec les listeners à null (test du "if (error != null)")
        service.synchroniserClients(null, null);

        verify(mockNotificationService, timeout(2000)).afficherToast(R.string.tel_msg_erreur_ecriture);
    }

    // =========================================================================
    // TESTS ARTICLES (synchroniserArticles)
    // =========================================================================

    @Test
    public void synchroniserArticles_StopSiUrlOuTokenNull() {
        when(mockSessionStockage.recupererTokenSecurise()).thenReturn(null);
        when(mockSessionStockage.recupererUrl()).thenReturn(null);

        service.synchroniserArticles(mockSuccessListener, mockErrorListener);

        verify(mockNotificationService).afficherToast(R.string.tel_msg_erreur_url);
        verify(mockSuccessListener, Mockito.never()).onResponse(anyString());
    }

    @Test
    public void synchroniserArticles_GereExceptionReseauEtRetourneSurUI() {
        when(mockSessionStockage.recupererTokenSecurise()).thenReturn("TOKEN");
        when(mockSessionStockage.recupererUrl()).thenReturn("http://api.dolibarr.com");
        when(mockApiService.nettoyerBaseUrl(anyString())).thenReturn("http://api.dolibarr.com");

        service.synchroniserArticles(mockSuccessListener, mockErrorListener);

        verify(mockNotificationService, timeout(2000)).afficherToast(R.string.tel_msg_erreur_ecriture);
        verify(mockErrorListener, timeout(2000)).onErrorResponse(any());
    }

    @Test
    public void synchroniserArticles_ListenersPeuventEtreNullsSansCrasher() {
        when(mockSessionStockage.recupererTokenSecurise()).thenReturn("TOKEN");
        when(mockSessionStockage.recupererUrl()).thenReturn("http://api.dolibarr.com");

        // LIGNE MANQUANTE AJOUTÉE ICI :
        when(mockApiService.nettoyerBaseUrl(anyString())).thenReturn("http://api.dolibarr.com");

        service.synchroniserArticles(null, null);

        verify(mockNotificationService, timeout(2000)).afficherToast(R.string.tel_msg_erreur_ecriture);
    }

    // =========================================================================
    // TESTS DU PARSING JSON EXHAUSTIF (lireClient / lireArticle)
    // =========================================================================

    @Test
    public void testLireClient_ParseTousLesChampsEtTrim() throws Exception {
        JsonReader mockReader = mock(JsonReader.class);

        // 7 champs valides + 1 champ inconnu + fin de l'objet
        when(mockReader.hasNext()).thenReturn(true, true, true, true, true, true, true, true, false);
        when(mockReader.nextName()).thenReturn("id", "name", "address", "zip", "town", "phone", "email", "champ_inconnu");
        when(mockReader.peek()).thenReturn(JsonToken.STRING);

        // Valeurs renvoyées (avec des espaces pour tester le trim() de name)
        when(mockReader.nextString()).thenReturn("1", "  Dupont  ", "1 Rue", "75000", "Paris", "01020304", "mail@test.com");

        Method method = TelechargementService.class.getDeclaredMethod("lireClient", JsonReader.class);
        method.setAccessible(true);
        Client c = (Client) method.invoke(service, mockReader);

        assertEquals("1", c.getId());
        assertEquals("Dupont", c.getNom()); // trim() vérifié
        assertEquals("1 Rue", c.getAdresse());
        assertEquals("75000", c.getCodePostal());
        assertEquals("Paris", c.getVille());
        assertEquals("01020304", c.getTelephone());
        assertEquals("mail@test.com", c.getMail());

        // Vérifie que skipValue a été appelé pour le "champ_inconnu"
        verify(mockReader).skipValue();
    }

    @Test
    public void testLireClient_IgnoreValeurNull() throws Exception {
        JsonReader mockReader = mock(JsonReader.class);

        when(mockReader.hasNext()).thenReturn(true, false);
        when(mockReader.nextName()).thenReturn("name");
        when(mockReader.peek()).thenReturn(JsonToken.NULL);

        Method method = TelechargementService.class.getDeclaredMethod("lireClient", JsonReader.class);
        method.setAccessible(true);
        method.invoke(service, mockReader);

        verify(mockReader).skipValue();
    }

    @Test
    public void testLireArticle_ParseTousLesChampsEtTrim() throws Exception {
        JsonReader mockReader = mock(JsonReader.class);

        // 5 champs valides + 1 champ inconnu + fin de l'objet
        when(mockReader.hasNext()).thenReturn(true, true, true, true, true, true, false);
        when(mockReader.nextName()).thenReturn("id", "ref", "label", "price", "tva_tx", "inconnu");
        when(mockReader.peek()).thenReturn(JsonToken.STRING);

        when(mockReader.nextString()).thenReturn("10", "  REF-01  ", "  Produit X  ", "15.99", "20.0");

        Method method = TelechargementService.class.getDeclaredMethod("lireArticle", JsonReader.class);
        method.setAccessible(true);
        Article a = (Article) method.invoke(service, mockReader);

        assertEquals("10", a.getId());
        assertEquals("REF-01", a.getRef()); // trim() vérifié
        assertEquals("Produit X", a.getLabel()); // trim() vérifié
        assertEquals("15.99", a.getPrixHT());
        assertEquals("20.0", a.getTvaTx());

        // Vérifie que skipValue a été appelé pour le champ "inconnu"
        verify(mockReader).skipValue();
    }

    @Test
    public void testLireArticle_IgnoreValeurNull() throws Exception {
        JsonReader mockReader = mock(JsonReader.class);

        when(mockReader.hasNext()).thenReturn(true, false);
        when(mockReader.nextName()).thenReturn("price");
        when(mockReader.peek()).thenReturn(JsonToken.NULL);

        Method method = TelechargementService.class.getDeclaredMethod("lireArticle", JsonReader.class);
        method.setAccessible(true);
        method.invoke(service, mockReader);

        verify(mockReader).skipValue();
    }

    // =========================================================================
    // TESTS COUVERTURE DES BUILDERS D'URL
    // =========================================================================

    @Test
    public void buildUrls_CouvertureDesMethodes() throws Exception {
        // Exécute les deux méthodes privées de construction d'URL pour s'assurer que les appels à
        // Uri.Builder (qui sont mockés dans setUp) ne provoquent aucune erreur inattendue.
        Method methodClients = TelechargementService.class.getDeclaredMethod("buildClientsUrl", String.class);
        methodClients.setAccessible(true);
        methodClients.invoke(service, "http://api.dolibarr.com");

        Method methodArticles = TelechargementService.class.getDeclaredMethod("buildArticlesUrl", String.class);
        methodArticles.setAccessible(true);
        methodArticles.invoke(service, "http://api.dolibarr.com");
    }

    // =========================================================================
    // UTILITAIRES DE TEST
    // =========================================================================

    private void configurerMockUri() {
        mockedUri = Mockito.mockStatic(Uri.class);
        Uri mockUri = mock(Uri.class);
        Uri.Builder mockBuilder = mock(Uri.Builder.class);

        mockedUri.when(() -> Uri.parse(anyString())).thenReturn(mockUri);
        when(mockUri.buildUpon()).thenReturn(mockBuilder);
        when(mockBuilder.appendPath(anyString())).thenReturn(mockBuilder);
        when(mockBuilder.appendQueryParameter(anyString(), anyString())).thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockUri);
        when(mockUri.toString()).thenReturn("http://api.fake");
    }

    private void injecterChampPrive(Object objet, String nomChamp, Object valeur) throws Exception {
        Field field = objet.getClass().getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(objet, valeur);
    }
}