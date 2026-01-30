/*
 * Pas de copyright ni de droit d'auteur           29/01/2026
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
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowToast;

import java.util.Collections;
import java.util.Map;

/**
 * Tests unitaires pour ApiService.
 *
 * Utilise Robolectric pour gérer le Context Android et les Toasts.
 * Couvre la logique de nettoyage d'URL, la génération des headers
 * et le formatage des erreurs (y compris les méthodes privées).
 *
 * @author Valentin Munier-Génie
 */
@RunWith(RobolectricTestRunner.class)
public class ApiServiceTest {

    @Mock
    private Context context;

    private ApiService apiService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        apiService = new ApiService(context);
    }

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

    @Test
    public void buildDolibarrHeaders_ContientCleEtJson() {
        String token = "MON_SUPER_TOKEN_123";

        Map<String, String> headers = apiService.buildDolibarrHeaders(token);

        assertEquals("application/json", headers.get("Accept"));
        assertEquals(token, headers.get("DOLAPIKEY"));
        assertEquals(2, headers.size());
    }

    /**
     * Teste indirectement la méthode privée messageErreurReseau().
     */
    @Test
    public void messageLisibleVolley_ErreurReseau_SiResponseNull() {
        VolleyError error = new VolleyError("Network Error");
        // error.networkResponse est null par défaut

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertTrue(message.contains("Problème réseau"));
        assertTrue(message.contains("Vérifiez votre connexion"));
    }

    /**
     * Teste indirectement la méthode privée messageSelonCodeHttp() - Cas 401/403.
     */
    @Test
    public void messageLisibleVolley_ErreurAuth_SiCode401() {
        VolleyError error = creerErreurAvecCode(401);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertEquals("Identifiant ou mot de passe incorrect.", message);
    }

    /**
     * Teste indirectement la méthode privée messageSelonCodeHttp() - Cas 500+.
     */
    @Test
    public void messageLisibleVolley_ErreurServeur_SiCode500() {
        VolleyError error = creerErreurAvecCode(500);

        String message = apiService.messageLisibleVolley("Erreur :", error);

        assertTrue(message.contains("Serveur indisponible"));
    }

    /**
     * Teste indirectement la méthode privée messageSelonCodeHttp() - Cas par défaut.
     */
    @Test
    public void messageLisibleVolley_AfficheCode_SiAutreErreur() {
        VolleyError error = creerErreurAvecCode(404);
        String prefix = "Client introuvable";

        String message = apiService.messageLisibleVolley(prefix, error);

        assertEquals("Client introuvable (HTTP 404)", message);
    }

    @Test
    public void messageLisibleVolley_RetournePrefixe_SiErreurNull() {
        assertEquals("Salut", apiService.messageLisibleVolley("Salut", null));
    }

    @Test
    public void afficherToast_AfficheLeBonTexte() {
        // Arrange
        int resId = 12345;
        String texteAttendu = "Opération réussie";
        when(context.getString(resId)).thenReturn(texteAttendu);

        // Act
        apiService.afficherToast(resId);

        // Assert (Via ShadowToast de Robolectric)
        assertEquals(texteAttendu, ShadowToast.getTextOfLatestToast());
    }

    @Test
    public void afficherToast_NeFaitRien_SiAppContexteNull() {
        // On force un contexte null pour tester la robustesse
        ApiService serviceNull = new ApiService(null);

        serviceNull.afficherToast(123);

        // Aucun toast ne doit avoir été créé
        assertEquals(0, ShadowToast.shownToastCount());
    }

    /**
     * Utilitaire pour créer une VolleyError avec une NetworkResponse simulée.
     */
    private VolleyError creerErreurAvecCode(int statusCode) {
        NetworkResponse response = new NetworkResponse(
                statusCode,
                new byte[0],
                Collections.emptyMap(),
                false,
                0
        );
        return new VolleyError(response);
    }
}