/*
 * Pas de copyright ni de droit d'auteur
 * ChoixArticleService.java
 */
package fr.dolorders.modele.service;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Article;

/**
 * Service gérant les articles, la pagination et le calcul des prix.
 */
public class    ChoixArticleService {

    private final List<Article> toutLesArticles;
    private final int ARTICLES_PAR_PAGE = 16;

    public ChoixArticleService() {
        this.toutLesArticles = new ArrayList<>();
        genererArticlesTest();
    }

    /**
     * Simule la récupération des articles (Mock).
     */
    private void genererArticlesTest() {
        toutLesArticles.clear();
        for (int i = 1; i <= 40; i++) {
            double prix = 5.0 + (i * 0.5);
            toutLesArticles.add(new Article("Article Test N°" + i, prix));
        }
    }

    /**
     * Retourne la sous-liste d'articles pour une page donnée.
     */
    public List<Article> getArticlesPourPage(int page) {
        List<Article> articlesAffiches = new ArrayList<>();
        int debut = page * ARTICLES_PAR_PAGE;
        int fin = Math.min(debut + ARTICLES_PAR_PAGE, toutLesArticles.size());

        if (debut < toutLesArticles.size()) {
            for (int i = debut; i < fin; i++) {
                articlesAffiches.add(toutLesArticles.get(i));
            }
        }
        return articlesAffiches;
    }

    /**
     * Calcule le nombre total de pages.
     */
    public int getNombreTotalPages() {
        int total = (int) Math.ceil((double) toutLesArticles.size() / ARTICLES_PAR_PAGE);
        return total == 0 ? 1 : total;
    }

    /**
     * Calcule le prix total.
     */
    public double calculerTotal(Article article, String quantiteStr) {
        if (article == null) return 0.0;

        try {
            int qte = quantiteStr.isEmpty() ? 0 : Integer.parseInt(quantiteStr);
            return article.getPrix() * qte;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}