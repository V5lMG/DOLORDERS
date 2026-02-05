/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * ApiServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import com.android.volley.NetworkResponse;
import com.android.volley.VolleyError;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.Map;

/**
 * Tests unitaires purs (JVM) pour ApiService.
 * Couvre la logique de nettoyage d'URL, la génération des headers
 * et le parsing des erreurs Volley.
 * Note : Les méthodes liées à l'UI (Toasts) ne sont pas testées ici
 * car elles nécessitent un environnement Android complet.
 */
public class ApiServiceTest {

    @Mock
    private Context context;

    private ApiService apiService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        apiService = new ApiService(context);
    }

    /**
     * Tests de la méthode nettoyerBaseUrl().
     * Vérifie le formatage de l'URL (retrait du slash final).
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
     * Tests de la méthode buildDolibarrHeaders().
     * Vérifie la présence du token et du content-type.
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
     * Tests de la méthode messageLisibleVolley().
     * Cas : Erreur réseau (pas de réponse serveur).
     */
    @Test
    public void messageLisibleVolley_ErreurReseau_SiResponseNull() {
        // VolleyError sans NetworkResponse = Erreur de connexion
        VolleyError error = new VolleyError("Network Error");

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertTrue(message.contains("Problème réseau"));
        assertTrue(message.contains("Vérifiez votre connexion"));
    }

    /**
     * Tests de la méthode messageLisibleVolley().
     * Cas : Erreur d'authentification (HTTP 401).
     */
    @Test
    public void messageLisibleVolley_ErreurAuth_SiCode401() {
        VolleyError error = creerErreurAvecCode(401);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertEquals("Identifiant ou mot de passe incorrect.", message);
    }

    /**
     * Tests de la méthode messageLisibleVolley().
     * Cas : Erreur serveur (HTTP 500).
     */
    @Test
    public void messageLisibleVolley_ErreurServeur_SiCode500() {
        VolleyError error = creerErreurAvecCode(500);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertTrue(message.contains("Serveur indisponible"));
    }

    /**
     * Tests de la méthode messageLisibleVolley().
     * Cas : Autre erreur (HTTP 404), doit afficher le code.
     */
    @Test
    public void messageLisibleVolley_AfficheCode_SiAutreErreur() {
        VolleyError error = creerErreurAvecCode(404);
        String prefix = "Client introuvable";

        String message = apiService.messageLisibleVolley(prefix, error);

        // Vérifie que le message par défaut contient le code HTTP
        assertEquals("Client introuvable (HTTP 404)", message);
    }

    @Test
    public void messageLisibleVolley_RetournePrefixe_SiErreurNull() {
        assertEquals("Salut", apiService.messageLisibleVolley("Salut", null));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Utilitaire pour créer une VolleyError avec une NetworkResponse simulée.
     * En "Clean Code", on préfère utiliser les constructeurs réels plutôt que des mocks
     * pour les objets de données (DTO/Value Objects).
     */
    private VolleyError creerErreurAvecCode(int statusCode) {
        NetworkResponse response = new NetworkResponse(
                statusCode,
                new byte[0],             // Data (body)
                Collections.emptyMap(),  // Headers
                false,                   // Not Modified
                0                        // Network Time
        );
        return new VolleyError(response);
    }
}