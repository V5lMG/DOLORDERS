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
 * Il gère aussi le filtrage des données.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ChoixArticleService {

    /** Liste contenant l'intégralité des articles importés */
    private final List<Article> toutLesArticles;

    /** Liste des articles après application des filtres de recherche */
    private List<Article> articlesFiltres;

    /** Nombre d'articles affichés par page dans la liste */
    private final int ARTICLES_PAR_PAGE = 4;

    /** Instance permettant l'accès au stockage des articles en local */
    private final ArticleStockage articleStockage;

    /**
     * Constructeur qui initialise le stockage et charge les articles.
     * @param context Contexte Android pour l'accès aux fichiers.
     */
    public ChoixArticleService(Context context) {
        this.toutLesArticles = new ArrayList<>();
        this.articlesFiltres = new ArrayList<>();
        this.articleStockage = new ArticleStockage(context);

        chargerArticlesImportes();

        this.articlesFiltres.addAll(toutLesArticles);
    }

    /**
     * Charge les articles depuis le stockage.
     */
    private void chargerArticlesImportes() {
        toutLesArticles.clear();
        try {
            List<Article> articlesRecuperes = articleStockage.recupererArticles();
            toutLesArticles.addAll(articlesRecuperes);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Convertit le prix HT de l'article en valeur numérique.
     * @param article L'article concerné.
     * @return Le prix HT en double (0.0 par défaut).
     */
    public double getPrixArticle(Article article) {
        double prix = 0.0;
        if (article != null && article.getPrixHT() != null) {
            try {
                String prixClean = article.getPrixHT().replace(",", ".");
                prix = Double.parseDouble(prixClean);
            } catch (NumberFormatException e) {
                prix = 0.0;
            }
        }
        return prix;
    }

    /**
     * Filtre la liste selon un libellé et/ou un identifiant.
     * @param filtreLibelle Texte à rechercher dans le nom.
     * @param filtreId Texte à rechercher dans l'ID.
     */
    public void filtrerArticles(String filtreLibelle, String filtreId) {
        articlesFiltres.clear();

        String libelleLower = (filtreLibelle == null) ? "" : filtreLibelle.trim().toLowerCase();
        String[] termesRecherche = libelleLower.split("\\s+");
        String idClean = (filtreId == null) ? "" : filtreId.trim();

        for (Article article : toutLesArticles) {
            boolean matchId = idClean.isEmpty() ||
                    (article.getId() != null && article.getId().contains(idClean));

            boolean matchLibelle = false;
            if (libelleLower.isEmpty()) {
                matchLibelle = true;
            } else if (article.getLabel() != null) {
                String labelArticleLower = article.getLabel().toLowerCase();
                boolean tousTermesPresents = true;
                for (String terme : termesRecherche) {
                    if (!labelArticleLower.contains(terme)) {
                        tousTermesPresents = false;
                        break;
                    }
                }
                if (tousTermesPresents) {
                    matchLibelle = true;
                }
            }

            if (matchLibelle && matchId) {
                articlesFiltres.add(article);
            }
        }
    }

    /**
     * Extrait les articles correspondant à une page spécifique.
     * @param page Index de la page demandée.
     * @return Sous-liste d'articles.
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
     * Calcule le nombre de pages nécessaires pour afficher tous les articles filtrés.
     * @return Nombre de pages total.
     */
    public int getNombreTotalPages() {
        int pages = 1;
        if (!articlesFiltres.isEmpty()) {
            pages = (int) Math.ceil((double) articlesFiltres.size() / ARTICLES_PAR_PAGE);
        }
        return pages;
    }

    /**
     * Trie la liste des articles filtrés selon un critère donné.
     * @param critere "LIBELLE" ou "PRIX".
     * @param ascendant True pour croissant, False pour décroissant.
     */
    public void trierArticles(String critere, boolean ascendant) {
        Comparator<Article> comp = null;

        if (critere.equals("LIBELLE")) {
            comp = (a1, a2) -> {
                String l1 = a1.getLabel() == null ? "" : a1.getLabel();
                String l2 = a2.getLabel() == null ? "" : a2.getLabel();
                return l1.compareToIgnoreCase(l2);
            };
        } else if (critere.equals("PRIX")) {
            comp = (a1, a2) -> Double.compare(getPrixArticle(a1), getPrixArticle(a2));
        }

        if (comp != null) {
            if (!ascendant) {
                comp = Collections.reverseOrder(comp);
            }
            Collections.sort(articlesFiltres, comp);
        }
    }

    /**
     * Calcule le prix total d'une ligne (PU * Quantité * Remise).
     * @param article L'article choisi.
     * @param quantiteStr Quantité saisie en texte.
     * @param remiseStr Pourcentage de remise en texte.
     * @return Montant total calculé.
     */
    public double calculerTotal(Article article, String quantiteStr, String remiseStr) {
        double total = 0.0;
        if (article != null) {
            try {
                int qte = quantiteStr.isEmpty() ? 0 : Integer.parseInt(quantiteStr);
                double prixUnitaire = getPrixArticle(article);
                int remisePercent = (remiseStr != null && !remiseStr.isEmpty()) ? Integer.parseInt(remiseStr) : 0;
                double facteur = 1.0 - (remisePercent / 100.0);
                total = prixUnitaire * qte * facteur;
            } catch (NumberFormatException e) {
                total = 0.0;
            }
        }
        return total;
    }

    /**
     * Vérifie si la base d'articles est vide.
     * @return True si aucun article n'est disponible.
     */
    public boolean estBaseArticlesVide() {
        return toutLesArticles.isEmpty();
    }
}
