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
 * Gestion du stockage des articles (produits/services) sur fichiers internes.
 * <p>
 * Contrairement aux clients, les articles sont généralement en lecture seule
 * sur l'application (importés depuis Dolibarr).
 * </p>
 *
 * @author Erwan Thierry
 */
public class ArticleStockage {

    /** Nom du fichier JSON stockant la liste des articles importés. */
    private static final String FICHIER_ARTICLES = "articles_importe.json";

    private final Context context;

    private final PreferenceService preferenceService;

    /**
     * Constructeur.
     *
     * @param context Contexte de l'application (nécessaire pour l'accès fichiers).
     */
    public ArticleStockage(Context context) {
        this.context = context;
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Sauvegarde la liste complète des articles récupérés depuis Dolibarr.
     * <p>
     * Cette méthode écrase le fichier précédent. On part du principe que
     * la synchronisation met à jour tout le catalogue.
     * </p>
     *
     * @param articles La liste des objets Article à stocker.
     */
    public void sauvegarderArticlesImportes(List<Article> articles) throws IOException, JSONException {
        JSONArray jsonArray = new JSONArray();

        for (Article article : articles) {
            try {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("id", article.getId());
                jsonObject.put("ref", article.getRef());
                jsonObject.put("label", article.getLabel());
                jsonObject.put("price", article.getPrixHT());
                jsonObject.put("tva_tx", article.getTvaTx());

                jsonArray.put(jsonObject);
            } catch (JSONException e) {
                Log.e("ArticleStockage", "Erreur lors de la conversion d'un article en JSON", e);
            }
        }

        preferenceService.ecrireFichier(FICHIER_ARTICLES, jsonArray.toString(4));
    }

    /**
     * Récupère la liste des articles stockés localement.
     *
     * @return Une liste d'objets Article (vide si fichier inexistant ou erreur).
     */
    public List<Article> recupererArticles() throws IOException {
        List<Article> articles = new ArrayList<>();
        String jsonContent = preferenceService.lireFichier(FICHIER_ARTICLES);

        if (jsonContent == null || jsonContent.isEmpty()) {
            return articles;
        }

        try {
            JSONArray jsonArray = new JSONArray(jsonContent);

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);

                Article article = new Article();
                article.setId(obj.optString("id"));
                article.setRef(obj.optString("ref"));
                article.setLabel(obj.optString("label"));
                article.setPrixHT(obj.optString("price"));
                article.setTvaTx(obj.optString("tva_tx"));

                articles.add(article);
            }
        } catch (JSONException e) {
            Log.e("ArticleStockage", "Erreur lors de la lecture du fichier articles", e);
        }

        return articles;
    }

    /**
     * Supprime le fichier des articles
     */
    public void effacerTout() {
        context.deleteFile(FICHIER_ARTICLES);
    }
}