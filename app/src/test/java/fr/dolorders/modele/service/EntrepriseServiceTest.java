/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * EntrepriseServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;

import org.json.JSONObject;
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

/**
 * Tests unitaires purs (JVM) pour EntrepriseService.
 * Ce test valide le service refactorisé qui utilise désormais
 * une instance de PreferenceService (injectée via réflexion pour le test).
 */
public class EntrepriseServiceTest {

    @Mock
    private Context context;

    @Mock
    private RequestQueue requestQueue;

    @Mock
    private EntrepriseService.RappelLogo rappelLogo;

    // Le mock de l'objet qui remplace les appels statiques
    @Mock
    private PreferenceService preferenceService;

    // Seul Uri reste statique car c'est une classe Android finale
    private MockedStatic<Uri> mockedUri;

    private EntrepriseService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // 1. Prévention du crash "getApplicationContext" dans le constructeur parent (ApiService)
        when(context.getApplicationContext()).thenReturn(context);

        // 2. Instanciation du service
        service = new EntrepriseService(context);

        // 3. INJECTION DES DÉPENDANCES VIA RÉFLEXION
        // Le service crée ses propres instances en interne (new ...),
        // on doit les écraser avec nos mocks pour contrôler le test.

        // A. Injection de la RequestQueue Volley
        injecterChampPrive(service, "fileRequete", requestQueue);

        // B. Injection du PreferenceService (Le point clé de la refonte)
        injecterChampPrive(service, "preferenceService", preferenceService);

        // 4. Configuration du Mock Uri (Android)
        mockedUri = Mockito.mockStatic(Uri.class);
        configurerMockUri();

        // 5. Comportement par défaut : URL et Token valides via PreferenceService
        when(preferenceService.getUrlCourante()).thenReturn("http://api.test");
        when(preferenceService.getToken()).thenReturn("TOKEN_123");
    }

    @After
    public void tearDown() {
        if (mockedUri != null) mockedUri.close();
    }

    @Test
    public void recupererLogo_Succes_ScenarioComplet() throws Exception {
        // Lancement
        service.recupererLogoEntreprise(rappelLogo);

        // Vérification que le service a bien demandé l'URL et le Token à PreferenceService
        verify(preferenceService).getUrlCourante();
        verify(preferenceService).getToken();

        // --- ETAPE 1 : Verification Requête Info (JSON) ---
        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());
        Request requestInfo = captor.getValue();

        // Simulation réponse JSON
        JSONObject jsonInfo = new JSONObject();
        jsonInfo.put("viewimage_url", "/logo.png");
        livrerReponse(requestInfo, jsonInfo);

        // --- ETAPE 2 : Verification Requête Image (Bitmap) ---
        verify(requestQueue, times(2)).add(captor.capture());
        Request requestImage = captor.getValue();

        // Simulation réponse Bitmap
        Bitmap mockBitmap = mock(Bitmap.class);
        livrerReponse(requestImage, mockBitmap);

        // --- ETAPE 3 : Succès ---
        verify(rappelLogo).enSucces(mockBitmap);
    }

    @Test
    public void recupererLogo_Erreur_SiTokenManquant() {
        // Simulation : PreferenceService renvoie null pour le token
        when(preferenceService.getToken()).thenReturn(null);

        service.recupererLogoEntreprise(rappelLogo);

        verify(rappelLogo).enErreur("URL ou token manquant.");
        // Aucune requête ne doit partir
        verify(requestQueue, never()).add(any());
    }

    @Test
    public void recupererLogo_Erreur_SiUrlImageVideDansJson() throws Exception {
        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());

        // Simulation JSON sans URL d'image
        JSONObject jsonVide = new JSONObject();
        livrerReponse(captor.getValue(), jsonVide);

        verify(rappelLogo).enErreur("Logo non disponible.");
    }

    @Test
    public void recupererLogo_ErreurReseau_PremiereEtape() {
        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());

        // Simulation erreur Volley
        VolleyError error = new VolleyError("Serveur HS");
        captor.getValue().deliverError(error);

        verify(rappelLogo).enErreur(anyString());
    }

    // -------------------------------------------------------------------------
    // Helpers (Réflexion & Mocks)
    // -------------------------------------------------------------------------

    /**
     * Helper générique pour injecter des mocks dans des champs privés.
     */
    private void injecterChampPrive(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private void configurerMockUri() {
        Uri mockUri = mock(Uri.class);
        Uri.Builder mockBuilder = mock(Uri.Builder.class);

        mockedUri.when(() -> Uri.parse(anyString())).thenReturn(mockUri);
        when(mockUri.buildUpon()).thenReturn(mockBuilder);
        when(mockBuilder.appendPath(anyString())).thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockUri);
        when(mockUri.toString()).thenReturn("http://api.test/logo_info");
    }

    /**
     * Déclenche manuellement la réponse Volley via réflexion.
     */
    private void livrerReponse(Request<?> request, Object reponse) throws Exception {
        Method method = null;
        Class<?> clazz = request.getClass();

        while (clazz != null && method == null) {
            try {
                method = clazz.getDeclaredMethod("deliverResponse", Object.class);
            } catch (NoSuchMethodException e) {
                clazz = clazz.getSuperclass();
            }
        }

        if (method != null) {
            method.setAccessible(true);
            method.invoke(request, reponse);
        } else {
            throw new RuntimeException("deliverResponse introuvable sur " + request.getClass().getSimpleName());
        }
    }
}