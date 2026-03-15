/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * SessionStockageTest.java
 */
package fr.dolorders.modele.stockage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import fr.dolorders.modele.service.PreferenceService;

/**
 * Tests unitaires purs (JVM) pour SessionStockage.
 * Utilise la réflexion pour injecter un Mock de PreferenceService à la place
 * de l'instance réelle créée dans le constructeur.
 */
public class SessionStockageTest {

    @Mock
    private Context context;

    @Mock
    private PreferenceService preferenceService;

    private SessionStockage sessionStockage;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // 1. Prévention du crash dans le constructeur (new PreferenceService(context))
        when(context.getApplicationContext()).thenReturn(context);

        // 2. Instanciation
        sessionStockage = new SessionStockage(context);

        // 3. Injection du Mock PreferenceService via Réflexion
        injecterChampPrive("preferenceService", preferenceService);
    }

    // =========================================================================
    // TESTS POUR URL ET HISTORIQUE
    // =========================================================================

    @Test
    public void sauvegarderUrl_Valide_NettoieEtSauvegarde() {
        String urlSale = "  http://mon-dolibarr.fr  ";
        String urlPropre = "http://mon-dolibarr.fr";

        sessionStockage.sauvegarderUrlEtHistorique(urlSale);

        // Vérifie que l'URL a été trimmée avant d'être passée au service
        verify(preferenceService).sauvegarderUrlEtHistorique(urlPropre);
    }

    @Test
    public void sauvegarderUrl_Invalide_NeFaitRien() {
        sessionStockage.sauvegarderUrlEtHistorique(null);
        sessionStockage.sauvegarderUrlEtHistorique("");
        sessionStockage.sauvegarderUrlEtHistorique("   ");

        // Vérifie qu'aucun appel n'a été fait
        verify(preferenceService, never()).sauvegarderUrlEtHistorique(anyString());
    }

    @Test
    public void lireHistoriqueSet_RetourneDonnees_SiFichierExiste() {
        Set<String> simulationSet = new LinkedHashSet<>();
        simulationSet.add("url1");
        simulationSet.add("url2");

        when(preferenceService.getHistoriqueUrls()).thenReturn(simulationSet);

        Set<String> resultat = sessionStockage.lireHistoriqueUrlsSet();

        assertEquals(2, resultat.size());
        assertTrue(resultat.contains("url1"));
    }

    @Test
    public void lireHistoriqueSet_RetourneVide_SiFichierNull() {
        // Simulation d'un retour null du service (cas rare mais possible)
        when(preferenceService.getHistoriqueUrls()).thenReturn(null);

        Set<String> resultat = sessionStockage.lireHistoriqueUrlsSet();

        // Doit retourner un Set vide pour éviter les NPE, pas null
        assertNotNull(resultat);
        assertTrue(resultat.isEmpty());
    }

    @Test
    public void lireHistoriqueListe_ConvertitSetEnListe() {
        Set<String> simulationSet = new LinkedHashSet<>(Arrays.asList("A", "B"));

        when(preferenceService.getHistoriqueUrls()).thenReturn(simulationSet);

        List<String> resultat = sessionStockage.lireHistoriqueUrlsListe();

        assertNotNull(resultat);
        assertEquals(2, resultat.size());
        assertEquals("A", resultat.get(0));
    }

    @Test
    public void recupererUrl_RetourneUrlNettoyee_SiValide() {
        when(preferenceService.getUrlCourante()).thenReturn("  http://api.dolibarr.com  ");

        String resultat = sessionStockage.recupererUrl();

        assertEquals("http://api.dolibarr.com", resultat);
    }

    @Test
    public void recupererUrl_RetourneNull_SiInvalideOuNull() {
        // Cas null
        when(preferenceService.getUrlCourante()).thenReturn(null);
        assertNull(sessionStockage.recupererUrl());

        // Cas chaîne vide ou avec espaces seuls
        when(preferenceService.getUrlCourante()).thenReturn("   ");
        assertNull(sessionStockage.recupererUrl());
    }

    // =========================================================================
    // TESTS POUR LE TOKEN SÉCURISÉ
    // =========================================================================

    @Test
    public void sauvegarderToken_Valide_NettoieEtSauvegarde() {
        String tokenSale = "  TOKEN_SECRET_123  ";
        String tokenPropre = "TOKEN_SECRET_123";

        sessionStockage.sauvegarderTokenSecurise(tokenSale);

        verify(preferenceService).sauvegarderToken(tokenPropre);
    }

    @Test
    public void sauvegarderToken_Invalide_NeFaitRien() {
        sessionStockage.sauvegarderTokenSecurise(null);
        sessionStockage.sauvegarderTokenSecurise("");
        sessionStockage.sauvegarderTokenSecurise("   ");

        verify(preferenceService, never()).sauvegarderToken(anyString());
    }

    @Test
    public void recupererToken_RetourneToken_SiPresent() {
        when(preferenceService.getToken()).thenReturn("  TOKEN_EXISTANT  ");

        String resultat = sessionStockage.recupererTokenSecurise();

        // Vérifie le trim final
        assertEquals("TOKEN_EXISTANT", resultat);
    }

    @Test
    public void recupererToken_RetourneNull_SiVideOuNull() {
        // Cas 1 : Service retourne null
        when(preferenceService.getToken()).thenReturn(null);
        assertNull(sessionStockage.recupererTokenSecurise());

        // Cas 2 : Service retourne chaîne vide ou espaces
        when(preferenceService.getToken()).thenReturn("   ");
        assertNull(sessionStockage.recupererTokenSecurise());
    }

    // =========================================================================
    // TESTS POUR LA DATE DE SYNCHRONISATION
    // =========================================================================

    @Test
    public void enregistrerDateSynchronisation_Valide_NettoieEtSauvegarde() {
        String dateSale = "  12/02/2026 10:30  ";
        String datePropre = "12/02/2026 10:30";

        sessionStockage.enregistrerDateSynchronisation(dateSale);

        verify(preferenceService).sauvegarderDerniereSynchro(datePropre);
    }

    @Test
    public void enregistrerDateSynchronisation_Invalide_NeFaitRien() {
        sessionStockage.enregistrerDateSynchronisation(null);
        sessionStockage.enregistrerDateSynchronisation("");
        sessionStockage.enregistrerDateSynchronisation("   ");

        verify(preferenceService, never()).sauvegarderDerniereSynchro(anyString());
    }

    @Test
    public void recupererDateSynchronisation_RetourneDate_SiPresente() {
        when(preferenceService.getDerniereSynchro()).thenReturn("12/02/2026 10:30");

        String resultat = sessionStockage.recupererDateSynchronisation();

        assertEquals("12/02/2026 10:30", resultat);
    }

    @Test
    public void recupererDateSynchronisation_RetourneChaineVide_SiNull() {
        when(preferenceService.getDerniereSynchro()).thenReturn(null);

        String resultat = sessionStockage.recupererDateSynchronisation();

        assertEquals("", resultat);
    }

    // =========================================================================
    // UTILITAIRES DE TEST
    // =========================================================================

    private void injecterChampPrive(String nomChamp, Object valeur) throws Exception {
        Field field = SessionStockage.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(sessionStockage, valeur);
    }
}