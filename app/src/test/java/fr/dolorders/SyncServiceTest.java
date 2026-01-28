/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * SyncServiceTest.java
 */
package fr.dolorders;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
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

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.ApiService;
import fr.dolorders.modele.service.SyncService;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.StockageSession;

/**
 * Classe de tests unitaires pour SyncService.
 * <p>
 * Utilise Robolectric pour simuler les composants Android (Uri, Log, Volley)
 * et la Réflexion Java pour injecter des Mocks dans les dépendances privées.
 * </p>
 * @author Erwan Thierry
 */
@RunWith(RobolectricTestRunner.class) // Nécessaire car SyncService utilise Uri.parse (Android)
@Config(manifest = Config.NONE)
public class SyncServiceTest {

    @Mock
    private Context context;

    @Mock
    private ClientStockage clientStockage;

    @Mock
    private StockageSession stockageSession;

    @Mock
    private ApiService apiService;

    @Mock
    private RequestQueue requestQueue;

    @Mock
    private Response.Listener<String> successListener;

    @Mock
    private Response.ErrorListener errorListener;

    private SyncService syncService;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // 1. Initialisation du service
        syncService = new SyncService(context, clientStockage, stockageSession);

        // 2. Injection des Mocks
        injecterMockPrive("apiService", apiService);
        injecterMockPrive("fileRequete", requestQueue);

        // --- CORRECTION 1 : Méthode avec retour (String) ---
        // On doit dire au mock quoi renvoyer, sinon il renvoie null et ça fait planter Uri.parse plus tard.
        // Ici, on lui dit : "Si on te donne une URL, renvoie-la telle quelle".
        when(apiService.nettoyerBaseUrl(anyString())).thenAnswer(invocation -> invocation.getArgument(0));

        // --- CORRECTION 2 : Méthode sans retour (void) ---
        // Pour afficherToast, c'est du vide (void).
        // NE PAS faire : when(apiService.afficherToast(...)) -> Ça crashe car ça ne retourne rien.
        // On utilise doNothing() (c'est le comportement par défaut, mais l'écrire rassure).
        doNothing().when(apiService).afficherToast(anyString());
    }

    /**
     * Utilitaire pour injecter un mock dans un champ privé sans setter.
     */
    private void injecterMockPrive(String nomChamp, Object mockObject) throws Exception {
        Field field = SyncService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(syncService, mockObject);
    }

    /**
     * Vérifie que la synchronisation s'arrête si le token est null.
     */
    @Test
    public void synchroniserClients_TokenManquant_AfficheErreur() {
        // Préparation : Token null
        when(stockageSession.recupererTokenSecurise()).thenReturn(null);
        when(stockageSession.recupererUrl()).thenReturn("http://url-valide.com");

        // Action
        syncService.synchroniserClients(successListener, errorListener);

        // Vérification
        verify(apiService).afficherToast("Erreur : Non connecté ou URL invalide");
        verify(requestQueue, never()).add(any()); // Aucune requête ne doit partir
    }

    /**
     * Vérifie que la synchronisation s'arrête si l'URL est manquante.
     */
    @Test
    public void synchroniserClients_UrlManquante_AfficheErreur() {
        // Préparation : URL null
        when(stockageSession.recupererTokenSecurise()).thenReturn("TOKEN123");
        when(stockageSession.recupererUrl()).thenReturn(null);

        // Action
        syncService.synchroniserClients(successListener, errorListener);

        // Vérification
        verify(apiService).afficherToast("Erreur : Non connecté ou URL invalide");
        verify(requestQueue, never()).add(any());
    }

    /**
     * Teste le flux complet : Création de requête -> Parsing JSON -> Sauvegarde.
     * <p>
     * Ce test simule une réponse de Volley pour vérifier que le parsing
     * des clients fonctionne et ignore bien ceux sans nom.
     * </p>
     */
    @Test
    public void synchroniserClients_ReponseVolleySucces_SauvegardeClientsValides() throws Exception {
        // 1. Préparation des données (Mocking)
        when(stockageSession.recupererTokenSecurise()).thenReturn("TOKEN_TEST");
        when(stockageSession.recupererUrl()).thenReturn("https://dolibarr.com/api/index.php");

        // 2. Exécution
        syncService.synchroniserClients(successListener, errorListener);

        // 3. Capture de la requête envoyée à Volley
        ArgumentCaptor<JsonArrayRequest> captor = ArgumentCaptor.forClass(JsonArrayRequest.class);
        verify(requestQueue).add(captor.capture());

        JsonArrayRequest requestEnvoyee = captor.getValue();

        // 4. Simulation de la réponse API (Mocking du JSON retourné par Dolibarr)
        JSONArray fakeResponse = new JSONArray();

        JSONObject clientValide = new JSONObject();
        clientValide.put("id", "10");
        clientValide.put("name", "Ets Dupont");
        clientValide.put("town", "Paris");
        fakeResponse.put(clientValide);

        JSONObject clientInvalide = new JSONObject();
        clientInvalide.put("id", "11");
        clientInvalide.put("name", ""); // Nom vide -> Doit être ignoré
        fakeResponse.put(clientInvalide);

        // CORRECTION ICI : On utilise la méthode deliverResponse au lieu de chercher le listener
        declencherReponseVolley(requestEnvoyee, fakeResponse);

        // 5. Vérifications finales

        // Vérifie qu'on sauvegarde bien une liste de clients
        ArgumentCaptor<List<Client>> listCaptor = ArgumentCaptor.forClass(List.class);
        verify(clientStockage).sauvegarderClientsImportes(listCaptor.capture());

        List<Client> clientsSauvegardes = listCaptor.getValue();
        assertEquals("Un seul client doit être sauvegardé (le valide)", 1, clientsSauvegardes.size());
        assertEquals("Ets Dupont", clientsSauvegardes.get(0).getNom());
        assertEquals("10", clientsSauvegardes.get(0).getId());
        assertEquals("DOLIBARR", clientsSauvegardes.get(0).getFkUserSaisie());

        // Vérifie que le callback de succès de l'UI est appelé
        verify(successListener).onResponse(anyString());
    }

    /**
     * Utilitaire robuste pour déclencher la réponse d'une requête Volley.
     * Cherche la méthode 'deliverResponse' dans la classe et ses parents.
     */
    private void declencherReponseVolley(Request<?> request, Object response) throws Exception {
        Method method = null;
        Class<?> clazz = request.getClass();

        // On remonte la hiérarchie des classes (JsonArrayRequest -> JsonRequest -> Request)
        // jusqu'à trouver la méthode deliverResponse qui accepte le type de réponse.
        while (clazz != null) {
            try {
                // On tente avec le type exact (ex: JSONArray.class)
                method = clazz.getDeclaredMethod("deliverResponse", response.getClass());
                break;
            } catch (NoSuchMethodException e1) {
                try {
                    // Fallback : On tente avec Object.class (cas des génériques effacés)
                    method = clazz.getDeclaredMethod("deliverResponse", Object.class);
                    break;
                } catch (NoSuchMethodException e2) {
                    // Pas trouvé dans cette classe, on passe au parent
                    clazz = clazz.getSuperclass();
                }
            }
        }

        if (method == null) {
            throw new NoSuchMethodException("Impossible de trouver deliverResponse sur " + request.getClass().getSimpleName());
        }

        method.setAccessible(true);
        method.invoke(request, response);
    }
}