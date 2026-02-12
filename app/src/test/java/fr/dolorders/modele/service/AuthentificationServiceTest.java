/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * AuthentificationServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.Uri;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;

import org.json.JSONArray;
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

import fr.dolorders.R;
import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.modele.stockage.SessionStockage;

/**
 * Tests unitaires pour AuthentificationService.
 * Utilise la réflexion pour injecter les mocks de ApiService et PreferenceService,
 * car ils sont instanciés en dur dans le constructeur de la classe testée.
 */
public class AuthentificationServiceTest {

    @Mock
    private Context context;

    @Mock
    private SessionStockage sessionStockage;

    @Mock
    private RequestQueue requestQueue;

    @Mock
    private ApiService apiService;

    @Mock
    private PreferenceService preferenceService;

    @Mock
    private Response.Listener<Utilisateur> successListener;

    @Mock
    private Response.ErrorListener errorListener;

    private MockedStatic<Uri> mockedUriStatic;

    private AuthentificationService authService;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // Prévention crash getApplicationContext()
        when(context.getApplicationContext()).thenReturn(context);

        // Instanciation réelle du service
        authService = new AuthentificationService(context, sessionStockage);

        // ---------------------------------------------------------------------
        // INJECTION DES DEPENDANCES PAR REFLEXION (Bypass du 'new' dans le constructeur)
        // ---------------------------------------------------------------------
        injecterChampPrive("fileRequete", requestQueue); // Empêche Volley.newRequestQueue
        injecterChampPrive("apiService", apiService);
        injecterChampPrive("preferenceService", preferenceService);

        // ---------------------------------------------------------------------
        // CONFIGURATION DES MOCKS
        // ---------------------------------------------------------------------
        // ApiService : Pass-through pour le nettoyage d'URL
        when(apiService.nettoyerBaseUrl(anyString())).thenAnswer(i -> i.getArguments()[0]);

        // Mocking statique de Uri (Android)
        mockedUriStatic = Mockito.mockStatic(Uri.class);
        configurerMockUri();
    }

    @After
    public void tearDown() {
        if (mockedUriStatic != null) mockedUriStatic.close();
    }

//    @Test
//    public void seConnecter_ScenarioNominal_SuccesComplet() throws Exception {
//        // 1. Appel de la méthode
//        authService.seConnecter("http://api.dolibarr.fr", "admin", "1234", successListener, errorListener);
//
//        // 2. Capture de la requête LOGIN
//        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
//        verify(requestQueue).add(captor.capture());
//        Request requestLogin = captor.getValue();
//
//        // 3. Simulation réponse LOGIN (Succès avec Token)
//        JSONObject jsonLogin = new JSONObject();
//        JSONObject success = new JSONObject();
//        success.put("token", "TOKEN_TEST_XYZ");
//        jsonLogin.put("success", success);
//
//        livrerReponseVolley(requestLogin, jsonLogin);
//
//        // 4. Vérifications intermédiaires (Session sauvegardée)
//        verify(sessionStockage).sauvegarderTokenSecurise("TOKEN_TEST_XYZ");
//        verify(sessionStockage).sauvegarderUrlEtHistorique("http://api.dolibarr.fr");
//
//        // 5. Capture de la requête USER (automatiquement déclenchée après login)
//        verify(requestQueue, times(2)).add(captor.capture());
//        Request requestUser = captor.getValue();
//
//        // 6. Simulation réponse USER
//        JSONArray jsonUsers = new JSONArray();
//        JSONObject userObj = new JSONObject();
//        userObj.put("lastname", "Wayne");
//        userObj.put("firstname", "Bruce");
//        jsonUsers.put(userObj);
//
//        livrerReponseVolley(requestUser, jsonUsers);
//
//        // 7. Vérifications finales
//        // Identité sauvegardée via PreferenceService
//        verify(preferenceService).sauvegarderIdentite(eq("Wayne"), eq("Bruce"));
//        // Callback de succès appelé
//        verify(successListener).onResponse(any(Utilisateur.class));
//    }

    @Test
    public void seConnecter_Echec_SiTokenAbsent() throws Exception {
        authService.seConnecter("http://api.test", "admin", "pwd", successListener, errorListener);

        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());

        // Réponse JSON valide structurellement mais SANS token
        JSONObject jsonVide = new JSONObject();
        jsonVide.put("success", new JSONObject()); // Pas de champ "token"

        livrerReponseVolley(captor.getValue(), jsonVide);

        // Vérification : Toast erreur affiché
        verify(apiService).afficherToast(R.string.auth_erreur_token);
        // Pas de sauvegarde de session
        verify(sessionStockage, never()).sauvegarderTokenSecurise(anyString());
        // Pas de 2ème requête lancée
        verify(requestQueue, times(1)).add(any());
    }

    @Test
    public void seConnecter_Echec_SiUtilisateurNonTrouve() throws Exception {
        // Phase 1 : Login OK
        authService.seConnecter("http://api.test", "admin", "pwd", successListener, errorListener);

        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());

        JSONObject jsonLogin = new JSONObject();
        jsonLogin.put("success", new JSONObject().put("token", "TOK"));
        livrerReponseVolley(captor.getValue(), jsonLogin);

        // Phase 2 : Récupération User
        verify(requestQueue, times(2)).add(captor.capture());
        Request requestUser = captor.getValue();

        // Simulation : Tableau vide (pas d'utilisateur trouvé)
        livrerReponseVolley(requestUser, new JSONArray());

        // Vérification
        verify(apiService).afficherToast(R.string.auth_utilisateur_non_trouve);
        verify(successListener, never()).onResponse(any());
    }

    // -------------------------------------------------------------------------
    // Helpers pour la Réflexion et les Mocks
    // -------------------------------------------------------------------------

    private void injecterChampPrive(String nomChamp, Object valeur) throws Exception {
        Field field = AuthentificationService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(authService, valeur);
    }

    private void configurerMockUri() {
        Uri mockUri = mock(Uri.class);
        Uri.Builder mockBuilder = mock(Uri.Builder.class);

        // Simulation du chaînage Uri.Builder
        mockedUriStatic.when(() -> Uri.parse(anyString())).thenReturn(mockUri);
        when(mockUri.buildUpon()).thenReturn(mockBuilder);
        when(mockBuilder.appendPath(anyString())).thenReturn(mockBuilder);
        when(mockBuilder.appendQueryParameter(anyString(), anyString())).thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockUri);
        when(mockUri.toString()).thenReturn("http://mock-url.com/generated");
    }

    /**
     * Déclenche manuellement la méthode protected 'deliverResponse' de Volley via Réflexion.
     */
    private void livrerReponseVolley(Request<?> request, Object reponseJson) throws Exception {
        Method method = null;
        Class<?> clazz = request.getClass();

        // Remonte la hiérarchie des classes pour trouver la méthode (parfois dans JsonRequest)
        while (clazz != null && method == null) {
            try {
                method = clazz.getDeclaredMethod("deliverResponse", Object.class);
            } catch (NoSuchMethodException e) {
                clazz = clazz.getSuperclass();
            }
        }

        if (method != null) {
            method.setAccessible(true);
            method.invoke(request, reponseJson);
        } else {
            throw new RuntimeException("Impossible de trouver deliverResponse sur " + request.getClass().getSimpleName());
        }
    }
}