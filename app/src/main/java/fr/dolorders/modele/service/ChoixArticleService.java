/*
 * Pas de copyright ni de droit d'auteur
 * ChoixArticleService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.stockage.ArticleStockage;

/**
 * Service gérant les articles, la pagination et le calcul des prix.
 * Il gère la conversion des prix (String Dolibarr -> Double Java).
 */
public class ChoixArticleService {

    private final List<Article> toutLesArticles;
    private List<Article> articlesFiltres;
    private final int ARTICLES_PAR_PAGE = 10;
    private final ArticleStockage articleStockage;

    public ChoixArticleService(Context context) {
        this.toutLesArticles = new ArrayList<>();
        this.articlesFiltres = new ArrayList<>();
        this.articleStockage = new ArticleStockage(context);

        chargerArticlesImportes();

        // Le tableau affiche tout par défaut
        this.articlesFiltres.addAll(toutLesArticles);
    }

    /**
     * Charge les articles depuis le fichier 'articles_importe.json'.
     */
    private void chargerArticlesImportes() {
        toutLesArticles.clear();
        try {
            // Appel au stockage de ton camarade
            List<Article> articlesRecuperes = articleStockage.recupererArticles();
            toutLesArticles.addAll(articlesRecuperes);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Méthode qui converti le prix.
     * @param article L'article dont on veut le prix.
     * @return Le prix en double (0.0 si erreur ou null).
     */
    public double getPrixArticle(Article article) {
        if (article == null || article.getPrixHT() == null) {
            return 0.0;
        }
        try {
            // Remplacement virgule par point pour sécurité
            String prixClean = article.getPrixHT().replace(",", ".");
            return Double.parseDouble(prixClean);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /**
     * Filtre la liste des articles selon l'ID et le Libellé.
     * Met à jour la liste 'articlesFiltres' utilisée par la pagination.
     * @param filtreLibelle texte contenu dans le nom (insensible à la casse)
     * @param filtreId texte contenu dans l'ID
     */
    public void filtrerArticles(String filtreLibelle, String filtreId) {
        articlesFiltres.clear();

        String libelleClean = (filtreLibelle == null) ? "" : filtreLibelle.trim().toLowerCase();
        String idClean = (filtreId == null) ? "" : filtreId.trim();

        for (Article article : toutLesArticles) {
            boolean matchLibelle = libelleClean.isEmpty() ||
                    (article.getLabel() != null && article.getLabel().toLowerCase().contains(libelleClean));

            boolean matchId = idClean.isEmpty() ||
                    (article.getId() != null && article.getId().contains(idClean));

            // Si ça correspond aux deux critères, on ajoute
            if (matchLibelle && matchId) {
                articlesFiltres.add(article);
            }
        }
    }

    /**
     * Retourne la sous-liste d'articles pour une page donnée.
     * (Basé sur la liste FILTRÉE).
     */
    public List<Article> getArticlesPourPage(int page) {
        List<Article> pageArticles = new ArrayList<>();
        int debut = page * ARTICLES_PAR_PAGE;
        int fin = Math.min(debut + ARTICLES_PAR_PAGE, articlesFiltres.size());

        if (debut < articlesFiltres.size()) {
            for (int i = debut; i < fin; i++) {
                pageArticles.add(articlesFiltres.get(i));
            }
        }
        return pageArticles;
    }

    /**
     * Calcule le nombre total de pages.
     */
    public int getNombreTotalPages() {
        if (articlesFiltres.isEmpty()) return 1;
        return (int) Math.ceil((double) articlesFiltres.size() / ARTICLES_PAR_PAGE);
    }

    /**
     * Trie la liste filtrée actuelle.
     * @param critere "LIBELLE" ou "PRIX"
     * @param ascendant true pour croissant, false pour décroissant
     */
    public void trierArticles(String critere, boolean ascendant) {
        Comparator<Article> comparator = null;

        switch (critere) {
            case "LIBELLE":
                comparator = (a1, a2) -> {
                    String L1 = a1.getLabel() == null ? "" : a1.getLabel();
                    String L2 = a2.getLabel() == null ? "" : a2.getLabel();
                    return L1.compareToIgnoreCase(L2);
                };
                break;
            case "PRIX":
                // Comparaison de double
                comparator = (a1, a2) -> Double.compare(getPrixArticle(a1), getPrixArticle(a2));
                break;
        }

        if (comparator != null) {
            if (!ascendant) {
                comparator = Collections.reverseOrder(comparator);
            }
            // On trie la liste qui sert de source à l'affichage
            Collections.sort(articlesFiltres, comparator);
        }
    }

    /**
     * Calcule le prix total.
     */
    public double calculerTotal(Article article, String quantiteStr, String remiseStr) {
        if (article == null) return 0.0;

        try {
            int qte = quantiteStr.isEmpty() ? 0 : Integer.parseInt(quantiteStr);
            double prixUnitaire = getPrixArticle(article);

            int remisePercent = 0;
            if (remiseStr != null && !remiseStr.isEmpty()) {
                remisePercent = Integer.parseInt(remiseStr);
            }

            double facteur = 1.0 - (remisePercent / 100.0);

            return prixUnitaire * qte * facteur;

        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /**
     * Recherche un article dans la liste complète et retourne sa position (index global).
     * @param idArticle L'ID de l'article à retrouver.
     * @return L'index dans la liste filtrée, ou -1 si non trouvé.
     */
    public int trouverIndexArticle(String idArticle) {
        if (idArticle == null) return -1;

        for (int i = 0; i < articlesFiltres.size(); i++) {
            if (articlesFiltres.get(i).getId() != null && articlesFiltres.get(i).getId().equals(idArticle)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Indique si la base de données locale d'articles est vide.
     * @return true si aucun article n'est chargé (ni importé, ni test).
     */
    public boolean estBaseArticlesVide() {
        return toutLesArticles.isEmpty();
    }
}