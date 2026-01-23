///*
// * Pas de copyright ni de droit d'auteur           04/12/2025
// * ApiTest.java
// */
//package fr.dolorders;
//
//import static org.junit.Assert.assertEquals;
//import static org.junit.Assert.assertTrue;
//import static org.mockito.ArgumentMatchers.contains;
//import static org.mockito.Mockito.verify;
//
//import android.content.Context;
//
//import com.android.volley.NetworkResponse;
//import com.android.volley.Request;
//import com.android.volley.RequestQueue;
//import com.android.volley.VolleyError;
//
//import org.junit.After;
//import org.junit.Before;
//import org.junit.Test;
//import org.mockito.ArgumentCaptor;
//import org.mockito.Mock;
//import org.mockito.MockitoAnnotations;
//
//import java.lang.reflect.Field;
//import java.util.Map;
//
///**
// * Tests unitaires pour la classe Api.
// * Couverture : Création des requêtes, Envoi à la queue, Gestion des erreurs.
// *
// * @author Erwan Thierry
// */
//public class ApiTest {
//
//    @Mock
//    private Context context;
//
//    @Mock
//    private RequestQueue mockQueue;
//
//    // --- Mocks des différents Listeners (Callbacks) ---
//    @Mock
//    private Api.ApiJsonListener mockObjectListener;
//    @Mock
//    private Api.ApiJsonArrayListener mockArrayListener;
//    @Mock
//    private Api.ApiImageListener mockImageListener;
//
//    private Api api;
//
//    @Before
//    public void setUp() throws Exception {
//        MockitoAnnotations.openMocks(this);
//
//        // Injection du mockQueue dans le champ statique via Réflexion
//        Field fieldQueue = Api.class.getDeclaredField("requestQueue");
//        fieldQueue.setAccessible(true);
//        fieldQueue.set(null, mockQueue);
//
//        api = new Api(context);
//    }
//
//    @After
//    public void tearDown() throws Exception {
//        // Nettoyage du champ statique
//        Field fieldQueue = Api.class.getDeclaredField("requestQueue");
//        fieldQueue.setAccessible(true);
//        fieldQueue.set(null, null);
//    }
//
//    // ========================================================================
//    // TESTS : Construction et Envoi (Cas nominaux)
//    // ========================================================================
//
//    @Test
//    public void executeRequestJsonObject_AjouteRequeteAuQueue_AvecBonneUrl() {
//        api.executeRequestJsonObject("http://api.com/", "token", "test", mockObjectListener);
//
//        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
//        verify(mockQueue).add(captor.capture());
//
//        assertEquals("http://api.com/test", captor.getValue().getUrl());
//    }
//
//    @Test
//    public void executeRequestJsonObject_VerifieHeaderToken() throws Exception {
//        String token = "TOKEN123";
//        api.executeRequestJsonObject("http://url", token, "", mockObjectListener);
//
//        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
//        verify(mockQueue).add(captor.capture());
//
//        Map<String, String> headers = captor.getValue().getHeaders();
//        assertEquals(token, headers.get("DOLAPIKEY"));
//    }
//
//    @Test
//    public void executeRequestJsonArray_AjouteRequeteAuQueue() {
//        api.executeRequestJsonArray("http://url", "token", "params", mockArrayListener);
//        verify(mockQueue).add(org.mockito.ArgumentMatchers.any(Request.class));
//    }
//
//    @Test
//    public void executeRequestImage_UrlCorrecte() {
//        api.executeRequestImage("http://site.com/", "token", "img.png", mockImageListener);
//
//        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
//        verify(mockQueue).add(captor.capture());
//
//        assertEquals("http://site.com/img.png", captor.getValue().getUrl());
//    }
//
//    // ========================================================================
//    // TESTS : Gestion des Erreurs (Cas d'échecs)
//    // ========================================================================
//
//    /**
//     * Teste l'erreur sur une requête Objet JSON.
//     */
//    @Test
//    public void executeRequestJsonObject_EnCasErreur_AppelleListenerOnError() {
//        // 1. Préparation de l'erreur simulée
//        String msgErreur = "Serveur introuvable";
//        VolleyError error = new VolleyError(msgErreur);
//
//        // 2. Appel
//        api.executeRequestJsonObject("http://url", "token", "", mockObjectListener);
//
//        // 3. Capture de la requête
//        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
//        verify(mockQueue).add(captor.capture());
//
//        // 4. Simulation du retour d'erreur par Volley
//        captor.getValue().deliverError(error);
//
//        // 5. Vérification que le listener reçoit le message formaté
//        // Api.java fait : "Erreur réseau : " + message
//        verify(mockObjectListener).onError(contains(msgErreur));
//    }
//
//    /**
//     * Teste l'erreur sur une requête Tableau JSON.
//     */
//    @Test
//    public void executeRequestJsonArray_EnCasErreur_AppelleListenerOnError() {
//        String msgErreur = "Format invalide";
//        VolleyError error = new VolleyError(msgErreur);
//
//        api.executeRequestJsonArray("http://url", "token", "", mockArrayListener);
//
//        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
//        verify(mockQueue).add(captor.capture());
//
//        captor.getValue().deliverError(error);
//
//        verify(mockArrayListener).onError(contains(msgErreur));
//    }
//
//    /**
//     * Teste l'erreur sur une requête Image.
//     * Note : Api.java utilise le préfixe "Erreur image :" ici.
//     */
//    @Test
//    public void executeRequestImage_EnCasErreur_AppelleListenerOnError() {
//        String msgErreur = "Image corrompue";
//        VolleyError error = new VolleyError(msgErreur);
//
//        api.executeRequestImage("http://url", "token", "", mockImageListener);
//
//        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
//        verify(mockQueue).add(captor.capture());
//
//        captor.getValue().deliverError(error);
//
//        // Vérification spécifique pour l'image
//        verify(mockImageListener).onError(contains("Erreur image"));
//        verify(mockImageListener).onError(contains(msgErreur));
//    }
//
//    /**
//     * Teste le cas spécifique où le serveur renvoie un code HTTP (ex: 404, 500).
//     * Ton code contient : if (error.networkResponse != null) { ... }
//     * Ce test couvre cette ligne précise.
//     */
//    @Test
//    public void gestionErreur_AvecCodeHttp_AjouteLeCodeAuMessage() {
//        // Création d'une réponse réseau fictive avec le code 404
//        NetworkResponse response404 = new NetworkResponse(404, new byte[0], false, 0, null);
//        VolleyError errorAvecCode = new VolleyError(response404);
//
//        api.executeRequestJsonObject("http://url", "token", "", mockObjectListener);
//
//        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
//        verify(mockQueue).add(captor.capture());
//
//        // On déclenche l'erreur contenant le code 404
//        captor.getValue().deliverError(errorAvecCode);
//
//        // On vérifie que le message final contient bien "(Code 404)"
//        verify(mockObjectListener).onError(contains("Code 404"));
//    }
//}