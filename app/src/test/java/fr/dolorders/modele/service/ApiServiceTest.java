/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * ApiServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

import android.content.Context;

import com.android.volley.NetworkResponse;
import com.android.volley.VolleyError;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

import fr.dolorders.R;

/**
 * Tests unitaires purs (JVM) pour ApiService.
 * Couvre la logique de nettoyage d'URL, la generation des headers
 * et le parsing avance des erreurs Volley (JSON et codes HTTP).
 */
public class ApiServiceTest {

    @Mock
    private Context context;

    private ApiService apiService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        apiService = new ApiService(context);

        // Mock de la ressource string pour l'erreur reseau
        when(context.getString(R.string.tel_msg_erreur_connexion))
                .thenReturn("Impossible de joindre le serveur. "
                        + "Vérifiez votre connexion.");
    }

    /**
     * Tests de la methode nettoyerBaseUrl().
     * Verifie le formatage de l'URL (retrait du slash final).
     */
    @Test
    public void nettoyerBaseUrl_SupprimeSlashFinal() {
        String urlSale = "http://mon-dolibarr.fr/";
        String urlPropre = "http://mon-dolibarr.fr";

        assertEquals(urlPropre, apiService.nettoyerBaseUrl(urlSale));
    }

    @Test
    public void nettoyerBaseUrl_NeChangeRienSiPasDeSlash() {
        String url = "http://mon-dolibarr.fr";
        assertEquals(url, apiService.nettoyerBaseUrl(url));
    }

    @Test
    public void nettoyerBaseUrl_GereChaineVideEtNull() {
        assertEquals("", apiService.nettoyerBaseUrl(""));
        assertEquals("", apiService.nettoyerBaseUrl(null));
    }

    /**
     * Tests de la methode buildDolibarrHeaders().
     * Verifie la presence du token et du content-type.
     */
    @Test
    public void buildDolibarrHeaders_ContientCleEtJson() {
        String token = "MON_SUPER_TOKEN_123";

        Map<String, String> headers = apiService.buildDolibarrHeaders(token);

        assertEquals("application/json", headers.get("Accept"));
        assertEquals(token, headers.get("DOLAPIKEY"));
        assertEquals(2, headers.size());
    }

    /**
     * Tests de la methode messageLisibleVolley().
     * Cas : Erreur reseau (pas de reponse serveur).
     */
    @Test
    public void messageLisibleVolley_ErreurReseau_SiResponseNull() {
        VolleyError error = new VolleyError("Network Error");

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertTrue(message.contains("Impossible de joindre le serveur"));
        assertTrue(message.contains("Vérifiez votre connexion"));
    }

    /**
     * Tests de la methode messageLisibleVolley().
     * Cas : Erreur d'authentification (HTTP 401).
     */
    @Test
    public void messageLisibleVolley_ErreurAuth_SiCode401() {
        VolleyError error = creerErreurAvecCode(401);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertTrue(message.contains("401 Unauthorized"));
        assertTrue(message.contains("clé API est introuvable"));
    }

    /**
     * Tests de la methode messageLisibleVolley().
     * Cas : Erreur de droits (HTTP 403).
     */
    @Test
    public void messageLisibleVolley_ErreurDroits_SiCode403() {
        VolleyError error = creerErreurAvecCode(403);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertTrue(message.contains("403 Forbidden"));
        assertTrue(message.contains("droits suffisants"));
    }

    /**
     * Tests de la methode messageLisibleVolley().
     * Cas : Erreur serveur (HTTP 500).
     */
    @Test
    public void messageLisibleVolley_ErreurServeur_SiCode500() {
        VolleyError error = creerErreurAvecCode(500);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertEquals("Code 500 Internal Server Error.", message);
    }

    /**
     * Tests de la methode messageLisibleVolley().
     * Cas : Ressource introuvable (HTTP 404).
     */
    @Test
    public void messageLisibleVolley_RessourceIntrouvable_SiCode404() {
        VolleyError error = creerErreurAvecCode(404);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertTrue(message.contains("La ressource demandée n'existe plus"));
        assertTrue(message.contains("404"));
    }

    /**
     * Tests de la methode messageLisibleVolley().
     * Cas : Autre erreur sans JSON (Ex: HTTP 418), doit afficher le prefixe.
     */
    @Test
    public void messageLisibleVolley_AfficheCode_SiAutreErreurSansJson() {
        VolleyError error = creerErreurAvecCode(418); // I'm a teapot
        String prefix = "Action impossible";

        String message = apiService.messageLisibleVolley(prefix, error);

        assertEquals("Action impossible (Erreur HTTP 418)", message);
    }

    /**
     * Tests de la methode messageLisibleVolley().
     * Cas : Extraction reussie d'un message JSON Dolibarr.
     */
    @Test
    public void messageLisibleVolley_ExtraitMessageJson_SiPresent() {
        String jsonDolibarr = "{\"error\":{\"code\":412,\"message\":"
                + "\"La référence est obligatoire\"}}";
        VolleyError error = creerErreurAvecJson(400, jsonDolibarr);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertEquals("La référence est obligatoire (Code 412)", message);
    }

    @Test
    public void messageLisibleVolley_RetournePrefixe_SiErreurNull() {
        assertEquals("Salut", apiService.messageLisibleVolley("Salut", null));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Utilitaire pour creer une VolleyError avec un code HTTP simple.
     */
    private VolleyError creerErreurAvecCode(int statusCode) {
        return creerErreurAvecJson(statusCode, null);
    }

    /**
     * Utilitaire pour creer une VolleyError incluant un corps JSON.
     */
    private VolleyError creerErreurAvecJson(int statusCode, String jsonBody) {
        byte[] data = new byte[0];
        if (jsonBody != null) {
            data = jsonBody.getBytes(StandardCharsets.UTF_8);
        }

        NetworkResponse response = new NetworkResponse(
                statusCode,
                data,
                Collections.emptyMap(),
                false,
                0
        );
        return new VolleyError(response);
    }
}