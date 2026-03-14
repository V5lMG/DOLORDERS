/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * AuthentificationServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
 * Utilise la reflexion pour injecter les mocks des services internes
 * instancies en dur dans le constructeur de la classe testee.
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
    private NotificationService notificationService;

    @Mock
    private Response.Listener<Utilisateur> successListener;

    @Mock
    private Response.ErrorListener errorListener;

    private MockedStatic<Uri> mockedUriStatic;

    private AuthentificationService authService;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // Prevention crash getApplicationContext()
        when(context.getApplicationContext()).thenReturn(context);

        // Instanciation reelle du service
        authService = new AuthentificationService(context, sessionStockage);

        // ---------------------------------------------------------------------
        // INJECTION DES DEPENDANCES PAR REFLEXION (Bypass du 'new')
        // ---------------------------------------------------------------------
        injecterChampPrive("fileRequete", requestQueue); // Empeche Volley.newRequestQueue
        injecterChampPrive("apiService", apiService);
        injecterChampPrive("preferenceService", preferenceService);
        injecterChampPrive("notificationService", notificationService);

        // ---------------------------------------------------------------------
        // CONFIGURATION DES MOCKS
        // ---------------------------------------------------------------------
        when(apiService.nettoyerBaseUrl(anyString())).thenAnswer(
                i -> i.getArguments()[0]);

        // Mocking statique de Uri (Android)
        mockedUriStatic = Mockito.mockStatic(Uri.class);
        configurerMockUri();
    }

    @After
    public void tearDown() {
        if (mockedUriStatic != null) {
            mockedUriStatic.close();
        }
    }

    /**
     * Teste le chemin heureux complet : Login OK -> Sauvegarde -> Users OK.
     */
    @Test
    public void seConnecter_ScenarioNominal_SuccesComplet() throws Exception {
        // 1. Appel de la methode
        authService.seConnecter("http://api.dolibarr.fr", "admin", "1234",
                successListener, errorListener);

        // 2. Capture de la requete LOGIN
        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());
        Request requestLogin = captor.getValue();

        // 3. Simulation reponse LOGIN (Succes avec Token)
        JSONObject jsonLogin = new JSONObject();
        JSONObject success = new JSONObject();
        success.put("token", "TOKEN_TEST_XYZ");
        jsonLogin.put("success", success);

        livrerReponseVolley(requestLogin, jsonLogin);

        // 4. Verifications intermediaires (Session sauvegardee)
        verify(sessionStockage).sauvegarderTokenSecurise("TOKEN_TEST_XYZ");
        verify(sessionStockage).sauvegarderUrlEtHistorique("http://api.dolibarr.fr");

        // 5. Capture de la requete USER
        verify(requestQueue, times(2)).add(captor.capture());
        Request requestUser = captor.getValue();

        // 6. Simulation reponse USER
        JSONArray jsonUsers = new JSONArray();
        JSONObject userObj = new JSONObject();
        userObj.put("lastname", "Wayne");
        userObj.put("firstname", "Bruce");
        userObj.put("id", "1");
        jsonUsers.put(userObj);

        livrerReponseVolley(requestUser, jsonUsers);

        // 7. Verifications finales
        verify(preferenceService).sauvegarderIdentite("Wayne", "Bruce", 1);
        verify(successListener).onResponse(any(Utilisateur.class));
        verify(notificationService, never()).afficherToast(anyInt());
    }

    /**
     * Teste le comportement si le serveur renvoie un format valide
     * mais sans le noeud contenant le token.
     */
    @Test
    public void seConnecter_Echec_SiTokenAbsent() throws Exception {
        authService.seConnecter("http://api.test", "admin", "pwd",
                successListener, errorListener);

        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());

        // Reponse JSON sans le champ "success" -> "token"
        JSONObject jsonVide = new JSONObject();
        jsonVide.put("success", new JSONObject());

        livrerReponseVolley(captor.getValue(), jsonVide);

        // Verification : Toast d'erreur affiche via NotificationService
        verify(notificationService).afficherToast(R.string.auth_erreur_token);

        // Pas de sauvegarde de session
        verify(sessionStockage, never()).sauvegarderTokenSecurise(anyString());

        // L'enchainement s'arrete (pas de 2eme requete)
        verify(requestQueue, times(1)).add(any());
    }

    /**
     * Teste le comportement si la requete utilisateur renvoie un tableau vide
     * (l'utilisateur existe pour se connecter mais la recherche echoue).
     */
    @Test
    public void seConnecter_Echec_SiUtilisateurNonTrouve() throws Exception {
        // Phase 1 : Login OK
        authService.seConnecter("http://api.test", "admin", "pwd",
                successListener, errorListener);

        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());

        JSONObject jsonLogin = new JSONObject();
        jsonLogin.put("success", new JSONObject().put("token", "TOK"));
        livrerReponseVolley(captor.getValue(), jsonLogin);

        // Phase 2 : Recuperation User
        verify(requestQueue, times(2)).add(captor.capture());
        Request requestUser = captor.getValue();

        // Simulation : Tableau JSON vide (pas d'utilisateur trouve)
        JSONArray jsonArrayVide = new JSONArray();
        livrerReponseVolley(requestUser, jsonArrayVide);

        // Verification
        verify(notificationService).afficherToast(
                R.string.auth_utilisateur_non_trouve);
        verify(successListener, never()).onResponse(any());
    }

    /**
     * Teste le comportement si le JSON recu pour l'utilisateur est mal forme
     * et declenche une JSONException en interne.
     */
    @Test
    public void seConnecter_Echec_SiExceptionJsonUtilisateur() throws Exception {
        // Phase 1 : Login OK
        authService.seConnecter("http://api.test", "admin", "pwd",
                successListener, errorListener);

        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(captor.capture());

        JSONObject jsonLogin = new JSONObject();
        jsonLogin.put("success", new JSONObject().put("token", "TOK"));
        livrerReponseVolley(captor.getValue(), jsonLogin);

        // Phase 2 : Recuperation User
        verify(requestQueue, times(2)).add(captor.capture());
        Request requestUser = captor.getValue();

        // Simulation : On envoie null pour forcer une erreur silencieuse de Volley
        // ou on cree un tableau JSON invalide. Ici on simule que l'array contient
        // quelque chose de non-objet pour forcer la JSONException dans extraireUtilisateur.
        JSONArray jsonArrayInvalide = new JSONArray();
        jsonArrayInvalide.put("Ceci n'est pas un JSONObject");

        livrerReponseVolley(requestUser, jsonArrayInvalide);

        // Verification
        verify(notificationService).afficherToast(
                R.string.auth_erreur_traitement_utilisateur);
        verify(successListener, never()).onResponse(any());
    }

    // -------------------------------------------------------------------------
    // Helpers pour la Reflexion et les Mocks
    // -------------------------------------------------------------------------

    private void injecterChampPrive(String nomChamp, Object valeur) throws Exception {
        Field field = AuthentificationService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(authService, valeur);
    }

    private void configurerMockUri() {
        Uri mockUri = mock(Uri.class);
        Uri.Builder mockBuilder = mock(Uri.Builder.class);

        // Simulation du chainage Uri.Builder
        mockedUriStatic.when(() -> Uri.parse(anyString())).thenReturn(mockUri);
        when(mockUri.buildUpon()).thenReturn(mockBuilder);
        when(mockBuilder.appendPath(anyString())).thenReturn(mockBuilder);
        when(mockBuilder.appendQueryParameter(anyString(), anyString()))
                .thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockUri);
        when(mockUri.toString()).thenReturn("http://mock-url.com/generated");
    }

    /**
     * Declenche manuellement la methode protected 'deliverResponse' de Volley
     * via Reflexion pour simuler le retour reseau.
     */
    private void livrerReponseVolley(Request<?> request, Object reponseJson)
            throws Exception {
        Method method = null;
        Class<?> clazz = request.getClass();

        // Remonte la hierarchie des classes pour trouver la methode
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
            throw new RuntimeException("Impossible de trouver deliverResponse sur "
                    + request.getClass().getSimpleName());
        }
    }
}