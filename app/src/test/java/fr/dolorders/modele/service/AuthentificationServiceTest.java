/*
 * Pas de copyright ni de droit d'auteur           29/01/2026
 * AuthentificationServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import android.content.Context;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.JsonRequest;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowToast;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.modele.stockage.SessionStockage;

/**
 * Tests unitaires pour AuthentificationService.
 * Scénario complexe : Teste le chaînage des appels API (Login -> User).
 * Utilise la réflexion pour inspecter la file Volley et simuler les réponses serveur,
 * car les méthodes deliverResponse sont protégées.
 *
 * @author Valentin Munier-Génie
 */
@RunWith(RobolectricTestRunner.class)
public class AuthentificationServiceTest {

    private Context context;

    @Mock
    private SessionStockage sessionStockage;

    @Mock
    private Response.Listener<Utilisateur> successListener;

    @Mock
    private Response.ErrorListener errorListener;

    private AuthentificationService authService;

    /**
     * Configuration initiale.
     */
    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        // Utilisation du contexte Robolectric
        context = RuntimeEnvironment.getApplication();
        authService = new AuthentificationService(context, sessionStockage);
    }

    /**
     * Teste le scénario nominal complet :
     * 1. Envoi Login -> 2. Succès (Token) -> 3. Envoi User -> 4. Succès (Objet).
     */
    @Test
    public void seConnecter_ScenarioNominal_ChaineRequetesEtValide() throws Exception {
        // 1. Lancement de la connexion
        authService.seConnecter(
                "http://api.test", "admin", "1234",
                successListener, errorListener
        );

        // --- ETAPE 1 : Interception requête Login ---
        RequestQueue queue = getVolleyQueue(authService);
        assertNotNull("La file Volley ne doit pas être null", queue);

        // On récupère la dernière requête (Login)
        JsonObjectRequest requestLogin = (JsonObjectRequest) getDerniereRequete(queue);
        assertTrue(requestLogin.getUrl().contains("/login"));

        // --- ETAPE 2 : Simulation réponse Login (Token) ---
        JSONObject jsonReponseLogin = new JSONObject();
        JSONObject jsonSuccess = new JSONObject();
        jsonSuccess.put("token", "TOKEN_XYZ_123");
        jsonReponseLogin.put("success", jsonSuccess);

        // Appel forcé via réflexion
        livrerReponseManuellement(requestLogin, jsonReponseLogin);

        // Vérification intermédiaire : Le token doit être sauvegardé
        verify(sessionStockage).sauvegarderTokenSecurise("TOKEN_A_TESTER");

        // --- ETAPE 3 : Interception requête User ---
        // Une nouvelle requête (User) a été ajoutée suite au succès précédent
        JsonArrayRequest requestUser = (JsonArrayRequest) getDerniereRequete(queue);
        assertTrue("L'URL doit cibler users", requestUser.getUrl().contains("/users"));

        // Vérification des Headers (Token)
        Map<String, String> headers = requestUser.getHeaders();
        assertEquals("TOKEN_XYZ_123", headers.get("DOLAPIKEY"));

        // --- ETAPE 4 : Simulation réponse User ---
        JSONArray jsonReponseUser = new JSONArray();
        JSONObject userObj = new JSONObject();
        userObj.put("id", "1");
        userObj.put("lastname", "Dupont");
        userObj.put("firstname", "Jean");
        jsonReponseUser.put(userObj);

        // Appel forcé via réflexion
        livrerReponseManuellement(requestUser, jsonReponseUser);

        // --- VERIFICATION FINALE ---
        // Le listener final a reçu l'utilisateur parsé
        ArgumentCaptor<Utilisateur> captor = ArgumentCaptor.forClass(Utilisateur.class);
        verify(successListener).onResponse(captor.capture());

        Utilisateur resultat = captor.getValue();
        assertEquals("Dupont", resultat.getNom());
        assertEquals("Jean", resultat.getPrenom());
    }

    /**
     * Teste le cas où le Login renvoie un succès mais sans token.
     */
    @Test
    public void seConnecter_Erreur_SiTokenAbsent() throws Exception {
        authService.seConnecter("http://api.test", "a", "b", successListener, errorListener);

        JsonObjectRequest requestLogin = (JsonObjectRequest) getDerniereRequete(getVolleyQueue(authService));

        // Réponse JSON valide mais SANS token
        JSONObject jsonReponseSansToken = new JSONObject();
        jsonReponseSansToken.put("success", new JSONObject()); // vide

        livrerReponseManuellement(requestLogin, jsonReponseSansToken);

        // Vérifications
        verify(sessionStockage, never()).sauvegarderTokenSecurise(any());
        verify(successListener, never()).onResponse(any());

        // Vérifie qu'un Toast d'erreur a été affiché via Robolectric
        assertEquals(context.getString(R.string.auth_erreur_token), ShadowToast.getTextOfLatestToast());
    }

    /**
     * Teste le cas où la requête User ne trouve personne (tableau vide).
     */
    @Test
    public void seConnecter_Erreur_SiUtilisateurIntrouvable() throws Exception {
        authService.seConnecter("http://api.test", "a", "b", successListener, errorListener);
        RequestQueue queue = getVolleyQueue(authService);

        // 1. Login OK
        JsonObjectRequest reqLogin = (JsonObjectRequest) getDerniereRequete(queue);
        JSONObject loginJson = new JSONObject();
        loginJson.put("success", new JSONObject().put("token", "TOK"));
        livrerReponseManuellement(reqLogin, loginJson);

        // 2. User VIDE
        JsonArrayRequest reqUser = (JsonArrayRequest) getDerniereRequete(queue);
        livrerReponseManuellement(reqUser, new JSONArray());

        // Vérifications
        verify(successListener, never()).onResponse(any());
        assertEquals(context.getString(R.string.auth_utilisateur_non_trouve), ShadowToast.getTextOfLatestToast());
    }

    /**
     * Teste la gestion d'une erreur Volley immédiate.
     */
    @Test
    public void seConnecter_ErreurVolley_NotifieListener() throws Exception {
        authService.seConnecter("http://api.test", "a", "b", successListener, errorListener);
        JsonObjectRequest requestLogin = (JsonObjectRequest) getDerniereRequete(getVolleyQueue(authService));

        VolleyError error = new VolleyError("Serveur Down");

        // deliverError est public sur Request, pas besoin de réflexion complexe
        requestLogin.deliverError(error);

        verify(errorListener).onErrorResponse(eq(error));
    }

    /**
     * Récupère la file de requêtes privée via réflexion.
     */
    private RequestQueue getVolleyQueue(AuthentificationService service) throws Exception {
        Field field = AuthentificationService.class.getDeclaredField("fileRequete");
        field.setAccessible(true);

        RequestQueue queue = (RequestQueue) field.get(service);

        // Si null, c'est que seConnecter n'a pas été appelé ou a échoué avant l'init
        return queue;
    }

    /**
     * Récupère la dernière requête ajoutée dans la file via un filtre Volley.
     */
    private Request<?> getDerniereRequete(RequestQueue queue) {
        final Request<?>[] capturedRequest = {null};

        if (queue != null) {
            queue.cancelAll(request -> {
                capturedRequest[0] = request;
                return false; // On ne cancel rien, on observe juste
            });
        }

        return capturedRequest[0];
    }

    /**
     * Force l'appel à deliverResponse() (méthode protégée) via Réflexion.
     * Fonctionne pour JsonObjectRequest et JsonArrayRequest via leur parent JsonRequest.
     *
     * @param request La requête Volley
     * @param reponse L'objet réponse (JSONObject ou JSONArray)
     */
    private void livrerReponseManuellement(Request<?> request, Object reponse) throws Exception {
        // On cherche la méthode deliverResponse dans la classe parente JsonRequest
        // Le paramètre est Object.class à cause de l'effacement de type générique (Type Erasure)
        Method method = JsonRequest.class.getDeclaredMethod("deliverResponse", Object.class);

        method.setAccessible(true);
        method.invoke(request, reponse);
    }
}