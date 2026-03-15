/*
 * Pas de copyright ni de droit d'auteur      01/02/2025
 * ResumeCommandeServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;

import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.LigneCommande;

/**
 * Tests unitaires pour ResumeCommandeService.
 * Gère rigoureusement le nettoyage des variables statiques entre les tests.
 *
 * @author Valentin Munier-Génie
 */
public class ResumeCommandeServiceTest {

    private ResumeCommandeService resumeService;

    @Before
    public void setUp() {
        // IMPORTANT : Nettoie l'état statique avant chaque test
        ResumeCommandeService.reinitialiserCommande();
        resumeService = new ResumeCommandeService();
    }

    @After
    public void tearDown() {
        // IMPORTANT : Nettoie l'état statique après chaque test pour éviter les fuites de mémoire
        ResumeCommandeService.reinitialiserCommande();
    }

    // =========================================================================
    // TESTS : Gestion du Client
    // =========================================================================

    @Test
    public void testReinitialiserCommande() {
        Client mockClient = mock(Client.class);
        resumeService.setClient(mockClient);
        ajouterLigneMock("A1", 1, 10.0);

        ResumeCommandeService.reinitialiserCommande();

        assertNull("Le client doit être null après réinitialisation", resumeService.getClient());
        assertTrue("La liste de commandes doit être vide", resumeService.getLignesCommande().isEmpty());
    }

    @Test
    public void setClient_Valide_EnregistreClient() {
        Client mockClient = mock(Client.class);
        resumeService.setClient(mockClient);

        assertEquals(mockClient, resumeService.getClient());
    }

    @Test
    public void setClient_Null_IgnoreLaModification() {
        Client mockClient = mock(Client.class);
        resumeService.setClient(mockClient);

        // Tente de définir un client null
        resumeService.setClient(null);

        assertEquals("Un client null ne doit pas écraser le client existant", mockClient, resumeService.getClient());
    }

    // =========================================================================
    // TESTS : Présence d'article (estArticleDejaPresent)
    // =========================================================================

    @Test
    public void estArticleDejaPresent_ArticlePresent_RetourneTrue() {
        ajouterLigneMock("ART_123", 2, 20.0);

        Article articleRecherche = mock(Article.class);
        when(articleRecherche.getId()).thenReturn("ART_123");

        assertTrue(resumeService.estArticleDejaPresent(articleRecherche));
    }

    @Test
    public void estArticleDejaPresent_ArticleAbsent_RetourneFalse() {
        ajouterLigneMock("ART_123", 2, 20.0);

        Article articleRecherche = mock(Article.class);
        when(articleRecherche.getId()).thenReturn("ART_999");

        assertFalse(resumeService.estArticleDejaPresent(articleRecherche));
    }

    @Test
    public void estArticleDejaPresent_ArticleNull_RetourneFalse() {
        assertFalse(resumeService.estArticleDejaPresent(null));
    }

    // =========================================================================
    // TESTS : Cumul des quantités
    // =========================================================================

    @Test
    public void cumulerQuantite_ArticleExistant_MetAJourLigne() {
        LigneCommande mockLigne = ajouterLigneMock("ART_1", 5, 50.0);

        Article articleCible = mock(Article.class);
        when(articleCible.getId()).thenReturn("ART_1");

        resumeService.cumulerQuantite(articleCible, 3, 10, "2026-02-15 10:00");

        // Vérifie que les setters ont bien été appelés avec les valeurs cumulées/nouvelles
        verify(mockLigne).setQuantite(8); // 5 existants + 3 ajoutés
        verify(mockLigne).setPourcentageRemise(10);
        verify(mockLigne).setTmsSaisie("2026-02-15 10:00");
    }

    @Test
    public void cumulerQuantite_ArticleInexistant_NeFaitRien() {
        LigneCommande mockLigne = ajouterLigneMock("ART_1", 5, 50.0);

        Article articleCible = mock(Article.class);
        when(articleCible.getId()).thenReturn("ART_INCONNU");

        resumeService.cumulerQuantite(articleCible, 3, 10, "2026-02-15");

        // Vérifie qu'aucune modification n'a été faite sur la ligne existante
        verify(mockLigne, never()).setQuantite(Mockito.anyInt());
    }

    // =========================================================================
    // TESTS : Ajouter ou Remplacer
    // =========================================================================

    @Test
    public void ajouterOuRemplacerLigne_ArticleExistant_RemplaceValeurs() {
        LigneCommande mockLigne = ajouterLigneMock("ART_1", 2, 20.0);

        Article articleCible = mock(Article.class);
        when(articleCible.getId()).thenReturn("ART_1");

        resumeService.ajouterOuRemplacerLigne(articleCible, 10, 5, "Nouveau_Tms");

        // Remplace (ne cumule pas)
        verify(mockLigne).setQuantite(10);
        verify(mockLigne).setPourcentageRemise(5);
        verify(mockLigne).setTmsSaisie("Nouveau_Tms");

        // Vérifie qu'on a toujours qu'une seule ligne
        assertEquals(1, resumeService.getLignesCommande().size());
    }

    @Test
    public void ajouterOuRemplacerLigne_NouvelArticle_CreeNouvelleLigne() {
        Article nouvelArticle = mock(Article.class);
        when(nouvelArticle.getId()).thenReturn("ART_NOUVEAU");

        // Interception de l'instanciation de 'new LigneCommande'
        try (MockedConstruction<LigneCommande> mocked = Mockito.mockConstruction(LigneCommande.class)) {

            resumeService.ajouterOuRemplacerLigne(nouvelArticle, 3, 15, "2026");

            assertEquals("Une nouvelle ligne doit être ajoutée", 1, resumeService.getLignesCommande().size());

            // Vérifie que la date a bien été appliquée sur le nouvel objet
            LigneCommande ligneCreee = mocked.constructed().get(0);
            verify(ligneCreee).setTmsSaisie("2026");
        }
    }

    @Test
    public void ajouterOuRemplacerLigne_ArticleNull_OuQuantiteZero_NeFaitRien() {
        Article mockArticle = mock(Article.class);

        // Cas 1: Quantité <= 0
        resumeService.ajouterOuRemplacerLigne(mockArticle, 0, 0, "");
        resumeService.ajouterOuRemplacerLigne(mockArticle, -5, 0, "");

        // Cas 2: Article Null
        resumeService.ajouterOuRemplacerLigne(null, 5, 0, "");

        assertTrue("La liste doit rester vide", resumeService.getLignesCommande().isEmpty());
    }

    // =========================================================================
    // TESTS : Supprimer Ligne
    // =========================================================================

    @Test
    public void supprimerLigne_PositionValide_SupprimeLigne() {
        ajouterLigneMock("ART_1", 1, 10.0);
        ajouterLigneMock("ART_2", 2, 20.0);

        resumeService.supprimerLigne(0);

        assertEquals(1, resumeService.getLignesCommande().size());
        assertEquals("ART_2", resumeService.getLignesCommande().get(0).getArticle().getId());
    }

    @Test
    public void supprimerLigne_PositionInvalide_NeFaitRien() {
        ajouterLigneMock("ART_1", 1, 10.0);

        // Position négative
        resumeService.supprimerLigne(-1);
        // Position hors limite
        resumeService.supprimerLigne(5);

        assertEquals("La liste ne doit pas être modifiée", 1, resumeService.getLignesCommande().size());
    }

    // =========================================================================
    // TESTS : Calculs Totaux
    // =========================================================================

    @Test
    public void getNombreArticlesTotal_CalculeCorrectement() {
        assertEquals(0, resumeService.getNombreArticlesTotal());

        ajouterLigneMock("A1", 3, 0.0);
        ajouterLigneMock("A2", 7, 0.0);

        assertEquals("Le total doit être 10 (3+7)", 10, resumeService.getNombreArticlesTotal());
    }

    @Test
    public void getPrixTotalCommande_CalculeCorrectement() {
        assertEquals(0.0, resumeService.getPrixTotalCommande(), 0.001);

        ajouterLigneMock("A1", 1, 15.50);
        ajouterLigneMock("A2", 1, 24.00);

        assertEquals("Le prix total doit être la somme des lignes", 39.50, resumeService.getPrixTotalCommande(), 0.001);
    }

    // =========================================================================
    // MÉTHODE UTILITAIRE POUR LES TESTS
    // =========================================================================

    /**
     * Injecte manuellement une ligne de commande mockée dans la liste statique.
     */
    private LigneCommande ajouterLigneMock(String idArticle, int quantite, double prixTotal) {
        Article mockArticle = mock(Article.class);
        when(mockArticle.getId()).thenReturn(idArticle);

        LigneCommande mockLigne = mock(LigneCommande.class);
        when(mockLigne.getArticle()).thenReturn(mockArticle);
        when(mockLigne.getQuantite()).thenReturn(quantite);
        when(mockLigne.getPrixTotalLigne()).thenReturn(prixTotal);

        resumeService.getLignesCommande().add(mockLigne);
        return mockLigne;
    }
}