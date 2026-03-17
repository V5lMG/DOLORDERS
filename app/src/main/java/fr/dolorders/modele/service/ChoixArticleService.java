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
 * Service gerant les articles, la pagination et le calcul des prix.
 * Il gere aussi le filtrage des donnees.
 *
 * @author Rodrigo Xavier Taborda
 */
public class ChoixArticleService {

    /** Liste contenant l'integralite des articles importes. */
    private final List<Article> toutLesArticles;

    /** Liste des articles apres application des filtres de recherche. */
    private final List<Article> articlesFiltres;

    /** Nombre d'articles affiches par page dans la liste. */
    private final int ARTICLES_PAR_PAGE = 5;

    /** Instance permettant l'acces au stockage des articles en local. */
    private final ArticleStockage articleStockage;

    /**
     * Constructeur qui initialise le stockage et charge les articles.
     *
     * @param context Contexte Android pour l'acces aux fichiers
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
            List<Article> articlesRecuperes = articleStockage
                    .recupererArticles();
            toutLesArticles.addAll(articlesRecuperes);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Convertit le prix HT de l'article en valeur numerique.
     *
     * @param article L'article concerne
     * @return Le prix HT en double (0.0 par defaut)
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
     * Filtre la liste selon un libelle et/ou un identifiant.
     *
     * @param filtreLibelle Texte a rechercher dans le nom
     * @param filtreId Texte a rechercher dans l'ID
     */
    public void filtrerArticles(String filtreLibelle, String filtreId) {
        articlesFiltres.clear();

        String libLow = (filtreLibelle == null)
                ? "" : filtreLibelle.trim().toLowerCase();
        String[] termesRecherche = libLow.split("\\s+");
        String idClean = (filtreId == null) ? "" : filtreId.trim();

        for (Article article : toutLesArticles) {
            boolean matchId = idClean.isEmpty()
                    || (article.getId() != null
                    && article.getId().contains(idClean));

            boolean matchLibelle = verifierLibelle(
                    article, libLow, termesRecherche
            );

            if (matchLibelle && matchId) {
                articlesFiltres.add(article);
            }
        }
    }

    /**
     * Verifie si le libelle de l'article correspond aux termes recherches.
     *
     * @param article L'article a verifier
     * @param libLow La chaine de recherche complete en minuscules
     * @param termes Tableau des mots cles recherches
     * @return Vrai si le libelle correspond
     */
    private boolean verifierLibelle(
            Article article, String libLow, String[] termes) {
        boolean match = false;

        if (libLow.isEmpty()) {
            match = true;
        } else if (article.getLabel() != null) {
            String labelBas = article.getLabel().toLowerCase();
            boolean tousPresents = true;
            int i = 0;

            while (i < termes.length && tousPresents) {
                if (!labelBas.contains(termes[i])) {
                    tousPresents = false;
                }
                i++;
            }
            match = tousPresents;
        }
        return match;
    }

    /**
     * Extrait les articles correspondant a une page specifique.
     *
     * @param page Index de la page demandee
     * @return Sous-liste d'articles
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
     * Calcule le nombre de pages necessaires pour afficher les articles filtres.
     *
     * @return Nombre de pages total
     */
    public int getNombreTotalPages() {
        int pages = 1;
        if (!articlesFiltres.isEmpty()) {
            double total = articlesFiltres.size();
            pages = (int) Math.ceil(total / ARTICLES_PAR_PAGE);
        }
        return pages;
    }

    /**
     * Trie la liste des articles filtres selon un critere donne.
     *
     * @param critere "LIBELLE" ou "PRIX"
     * @param ascendant True pour croissant, False pour decroissant
     */
    public void trierArticles(String critere, boolean ascendant) {
        Comparator<Article> comp = null;

        if ("LIBELLE".equals(critere)) {
            comp = (a1, a2) -> {
                String l1 = a1.getLabel() == null ? "" : a1.getLabel();
                String l2 = a2.getLabel() == null ? "" : a2.getLabel();
                return l1.compareToIgnoreCase(l2);
            };
        } else if ("PRIX".equals(critere)) {
            comp = (a1, a2) -> Double.compare(
                    getPrixArticle(a1), getPrixArticle(a2)
            );
        }

        if (comp != null) {
            if (!ascendant) {
                comp = Collections.reverseOrder(comp);
            }
            articlesFiltres.sort(comp);
        }
    }

    /**
     * Calcule le prix total d'une ligne (PU * Quantite * Remise).
     *
     * @param article L'article choisi
     * @param quantiteStr Quantite saisie en texte
     * @param remiseStr Pourcentage de remise en texte
     * @return Montant total calcule
     */
    public double calculerTotal(
            Article article, String quantiteStr, String remiseStr) {

        double total = 0.0;
        if (article != null) {
            try {
                int qte = quantiteStr.isEmpty()
                        ? 0 : Integer.parseInt(quantiteStr);
                double prixUnitaire = getPrixArticle(article);
                int remisePercent = 0;

                if (remiseStr != null && !remiseStr.isEmpty()) {
                    remisePercent = Integer.parseInt(remiseStr);
                }

                double facteur = 1.0 - (remisePercent / 100.0);
                total = prixUnitaire * qte * facteur;
            } catch (NumberFormatException e) {
                total = 0.0;
            }
        }
        return total;
    }

    /**
     * Verifie si la base d'articles est vide.
     *
     * @return True si aucun article n'est disponible
     */
    public boolean estBaseArticlesVide() {
        return toutLesArticles.isEmpty();
    }
}