/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ArticleStockage.java
 */
package fr.dolorders.modele.stockage;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.service.PreferenceService;

/**
 * Gestion du stockage des articles sur fichiers internes.
 *
 * @author Erwan Thierry
 */
public class ArticleStockage {

    /** Nom du fichier JSON stockant la liste des articles importes. */
    private static final String FICHIER_ARTICLES = "articles_importe.json";

    /** Service de gestion des preferences. */
    private final PreferenceService preferenceService;

    /**
     * Constructeur initialisant les services.
     *
     * @param context Contexte Android
     */
    public ArticleStockage(Context context) {
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Sauvegarde la liste complete des articles.
     *
     * @param articles Liste d'articles a stocker
     * @throws IOException Erreur d'ecriture
     * @throws JSONException Erreur de formatage
     */
    public void sauvegarderArticlesImportes(List<Article> articles)
            throws IOException, JSONException {
        JSONArray jsonArray = new JSONArray();

        for (Article article : articles) {
            ajouterArticleAuTableau(jsonArray, article);
        }

        preferenceService.ecrireFichier(FICHIER_ARTICLES, jsonArray.toString(4));
    }

    /**
     * Ajoute un article converti en JSON dans un tableau.
     *
     * @param array Tableau cible
     * @param art Article a convertir
     */
    private void ajouterArticleAuTableau(JSONArray array, Article art) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("id", art.getId());
            jsonObject.put("ref", art.getRef());
            jsonObject.put("label", art.getLabel());
            jsonObject.put("price", art.getPrixHT());
            jsonObject.put("tva_tx", art.getTvaTx());

            array.put(jsonObject);
        } catch (JSONException e) {
            Log.e("ArticleStockage", "Erreur conversion JSON", e);
        }
    }

    /**
     * Recupere la liste des articles stockes.
     *
     * @return Liste d'articles
     * @throws IOException Erreur de lecture
     */
    public List<Article> recupererArticles() throws IOException {
        List<Article> articles = new ArrayList<>();
        String jsonContent = preferenceService.lireFichier(FICHIER_ARTICLES);

        if (jsonContent != null && !jsonContent.isEmpty()) {
            parserContenuJson(jsonContent, articles);
        }

        return articles;
    }

    /**
     * Parse une chaine JSON pour remplir une liste d'articles.
     *
     * @param json Chaine JSON brute
     * @param liste Liste cible
     */
    private void parserContenuJson(String json, List<Article> liste) {
        try {
            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                liste.add(creerArticleDepuisJson(obj));
            }
        } catch (JSONException e) {
            Log.e("ArticleStockage", "Erreur lecture fichier articles", e);
        }
    }

    /**
     * Transforme un objet JSON en instance d'Article.
     *
     * @param obj Objet JSON source
     * @return Instance de l'article
     */
    private Article creerArticleDepuisJson(JSONObject obj) {
        Article article = new Article();
        article.setId(obj.optString("id"));
        article.setRef(obj.optString("ref"));
        article.setLabel(obj.optString("label"));
        article.setPrixHT(obj.optString("price"));
        article.setTvaTx(obj.optString("tva_tx"));
        return article;
    }
}