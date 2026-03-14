/*
 * Pas de copyright ni de droit d'auteur           04/02/2026
 * ChoixArticleServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.stockage.ArticleStockage;

/**
 * Tests unitaires purs (JVM) pour ChoixArticleService.
 * Couvre le filtrage, la pagination, les tris et les calculs de prix.
 */
public class ChoixArticleServiceTest {

    @Mock
    private Context context;

    @Mock
    private ArticleStockage articleStockageMock;

    private ChoixArticleService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        when(context.getApplicationContext()).thenReturn(context);

        when(context.openFileInput(org.mockito.ArgumentMatchers.anyString()))
                .thenThrow(new java.io.FileNotFoundException("Mock file"));

        service = new ChoixArticleService(context);

        injecterChampPrive("articleStockage", articleStockageMock);

        when(articleStockageMock.recupererArticles()).thenReturn(
                genererJeuDeDonneesTest()
        );

        forcerRechargementArticles();
    }

    // -------------------------------------------------------------------------
    // TESTS : CHARGEMENT ET ETAT DE BASE
    // -------------------------------------------------------------------------

    @Test
    public void estBaseArticlesVide_Faux_SiArticlesCharges() {
        assertFalse(service.estBaseArticlesVide());
    }

    @Test
    public void chargerArticlesImportes_CatchException_SiErreurFichier()
            throws Exception {
        when(articleStockageMock.recupererArticles()).thenThrow(
                new IOException("Fichier introuvable")
        );
        forcerRechargementArticles();

        assertTrue(service.estBaseArticlesVide());
    }

    // -------------------------------------------------------------------------
    // TESTS : OBTENTION DES PRIX
    // -------------------------------------------------------------------------

    @Test
    public void getPrixArticle_ConvertitPointEtVirgule() {
        Article aPoint = new Article();
        aPoint.setPrixHT("10.50");

        Article aVirgule = new Article();
        aVirgule.setPrixHT("12,75");

        assertEquals(10.50, service.getPrixArticle(aPoint), 0.001);
        assertEquals(12.75, service.getPrixArticle(aVirgule), 0.001);
    }

    @Test
    public void getPrixArticle_RetourneZero_SiInvalideOuNull() {
        Article aInvalide = new Article();
        aInvalide.setPrixHT("Dix Euros");

        Article aNull = new Article(); // PrixHT non defini

        assertEquals(0.0, service.getPrixArticle(aInvalide), 0.001);
        assertEquals(0.0, service.getPrixArticle(aNull), 0.001);
        assertEquals(0.0, service.getPrixArticle(null), 0.001);
    }

    // -------------------------------------------------------------------------
    // TESTS : FILTRAGE
    // -------------------------------------------------------------------------

    @Test
    public void filtrerArticles_AfficheTout_SiFiltresNuls() {
        service.filtrerArticles(null, null);

        List<Article> resultats = service.getArticlesPourPage(0);
        // Le jeu de test contient 5 articles. La page 0 en affiche 4 max.
        assertEquals(4, resultats.size());
        assertEquals(2, service.getNombreTotalPages());
    }

    @Test
    public void filtrerArticles_ParId_TrouveExactement() {
        service.filtrerArticles(null, "A2");

        List<Article> resultats = service.getArticlesPourPage(0);
        assertEquals(1, resultats.size());
        assertEquals("A2", resultats.get(0).getId());
    }

    @Test
    public void filtrerArticles_ParLibelle_Multimots() {
        // Recherche "pom rouge" (doit matcher "Pomme Rouge")
        service.filtrerArticles("pom rouge", null);

        List<Article> resultats = service.getArticlesPourPage(0);
        assertEquals(1, resultats.size());
        assertEquals("Pomme Rouge", resultats.get(0).getLabel());
    }

    @Test
    public void filtrerArticles_IgnoreArticleSansLabelEtId() {
        // Recherche un texte quelconque, l'article vide (A4) ne doit pas 
        // faire crasher l'application grace aux null-checks.
        service.filtrerArticles("fantome", "X99");

        List<Article> resultats = service.getArticlesPourPage(0);
        assertEquals(0, resultats.size());
    }

    // -------------------------------------------------------------------------
    // TESTS : PAGINATION
    // -------------------------------------------------------------------------

    @Test
    public void pagination_RecupereBonnePage_Et_GereDebordement() {
        service.filtrerArticles(null, null); // Charge les 5 articles

        List<Article> page0 = service.getArticlesPourPage(0);
        List<Article> page1 = service.getArticlesPourPage(1);
        List<Article> page2 = service.getArticlesPourPage(2); // Hors limites

        assertEquals(4, page0.size());
        assertEquals(1, page1.size()); // Le 5eme article tout seul
        assertEquals(0, page2.size()); // Securite respectee
    }

    @Test
    public void getNombreTotalPages_Retourne1_SiVide() {
        service.filtrerArticles("TexteImpossibleATrouver", null);

        assertEquals(1, service.getNombreTotalPages());
    }

    // -------------------------------------------------------------------------
    // TESTS : TRI
    // -------------------------------------------------------------------------

    @Test
    public void trierArticles_ParPrix_Croissant() {
        service.filtrerArticles(null, null); // 5 articles
        service.trierArticles("PRIX", true);

        List<Article> r = new ArrayList<>();
        r.addAll(service.getArticlesPourPage(0));
        r.addAll(service.getArticlesPourPage(1));

        // Ordre attendu : 0.0 (A4) -> 1.5 (A1) -> 2.5 (A2) -> 5.0 (A5) -> 9.9 (A3)
        assertEquals("A4", r.get(0).getId());
        assertEquals("A1", r.get(1).getId());
        assertEquals("A3", r.get(4).getId());
    }

    @Test
    public void trierArticles_IgnoreSiCritereInconnu() {
        service.filtrerArticles(null, null);
        service.trierArticles("POIDS", true); // Critere invalide

        List<Article> resultats = service.getArticlesPourPage(0);
        // L'ordre ne doit pas avoir change (A1 en premier)
        assertEquals("A1", resultats.get(0).getId());
    }

    // -------------------------------------------------------------------------
    // TESTS : CALCUL DU TOTAL
    // -------------------------------------------------------------------------

    @Test
    public void calculerTotal_CalculNormal_Et_Remise() {
        Article a = new Article();
        a.setPrixHT("10.0");

        // 2 * 10 = 20
        double t1 = service.calculerTotal(a, "2", "");
        assertEquals(20.0, t1, 0.001);

        // 2 * 10 - 20% = 16
        double t2 = service.calculerTotal(a, "2", "20");
        assertEquals(16.0, t2, 0.001);
    }

    @Test
    public void calculerTotal_RetourneZero_SiTexteInvalideOuArticleNull() {
        Article a = new Article();
        a.setPrixHT("10.0");

        double tInvalide = service.calculerTotal(a, "Deux", "50");
        double tQteVide = service.calculerTotal(a, "", "10");
        double tArticleNull = service.calculerTotal(null, "2", "10");

        assertEquals(0.0, tInvalide, 0.001);
        assertEquals(0.0, tQteVide, 0.001);
        assertEquals(0.0, tArticleNull, 0.001);
    }

    // -------------------------------------------------------------------------
    // HELPERS POUR MOCKS ET REFLEXION
    // -------------------------------------------------------------------------

    /**
     * Genere une liste representative couvrant tous les types d'articles
     * (prix normal, virgule, invalide, attributs nuls, libelles composes).
     */
    private List<Article> genererJeuDeDonneesTest() {
        List<Article> liste = new ArrayList<>();

        Article a1 = new Article();
        a1.setId("A1"); a1.setLabel("Pomme"); a1.setPrixHT("1.50");
        liste.add(a1);

        Article a2 = new Article();
        a2.setId("A2"); a2.setLabel("Banane"); a2.setPrixHT("2,50");
        liste.add(a2);

        Article a3 = new Article();
        a3.setId("A3"); a3.setLabel("Cerise"); a3.setPrixHT("9.99");
        liste.add(a3);

        Article a4 = new Article();
        // A4 volontairement vide/null pour tester les null-checks
        a4.setId("A4"); a4.setLabel(null); a4.setPrixHT("TexteInvalide");
        liste.add(a4);

        Article a5 = new Article();
        a5.setId("A5"); a5.setLabel("Pomme Rouge"); a5.setPrixHT("5.00");
        liste.add(a5);

        return liste;
    }

    private void injecterChampPrive(String nomChamp, Object valeur)
            throws Exception {
        Field field = ChoixArticleService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(service, valeur);
    }

    /**
     * Declenche manuellement le rechargement apres avoir injecte le mock.
     */
    private void forcerRechargementArticles() throws Exception {
        Method methode = ChoixArticleService.class
                .getDeclaredMethod("chargerArticlesImportes");
        methode.setAccessible(true);
        methode.invoke(service);

        // Synchronise la liste filtree avec la globale
        service.filtrerArticles(null, null);
    }
}