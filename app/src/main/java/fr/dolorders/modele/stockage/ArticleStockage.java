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
import fr.dolorders.modele.service.FichierService;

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

    private final FichierService fichierService;

    /**
     * Constructeur.
     *
     * @param context Contexte de l'application (nécessaire pour l'accès fichiers).
     */
    public ArticleStockage(Context context) {
        this.context = context;
        this.fichierService = new FichierService(context);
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
    public void sauvegarderArticlesImportes(List<Article> articles) throws IOException {
        JSONArray jsonArray = new JSONArray();

        for (Article article : articles) {
            try {
                JSONObject jsonObject = new JSONObject();
                // On utilise les clés JSON qui correspondent à l'API Dolibarr
                // pour faciliter la relecture ou le debug.
                jsonObject.put("id", article.getId());
                jsonObject.put("ref", article.getRef());
                jsonObject.put("label", article.getLabel());
                jsonObject.put("price", article.getPrixHT()); // Attention au mapping : price -> prixHT
                jsonObject.put("tva_tx", article.getTvaTx());

                jsonArray.put(jsonObject);
            } catch (JSONException e) {
                Log.e("ArticleStockage", "Erreur lors de la conversion d'un article en JSON", e);
            }
        }

        // Écriture dans le fichier via l'utilitaire
        fichierService.ecrireFichier(FICHIER_ARTICLES, jsonArray.toString());
    }

    /**
     * Récupère la liste des articles stockés localement.
     *
     * @return Une liste d'objets Article (vide si fichier inexistant ou erreur).
     */
    public List<Article> recupererArticles() throws IOException {
        List<Article> articles = new ArrayList<>();
        String jsonContent = fichierService.lireFichier(FICHIER_ARTICLES);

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
                article.setPrixHT(obj.optString("price")); // On relit 'price' vers prixHT
                article.setTvaTx(obj.optString("tva_tx"));

                articles.add(article);
            }
        } catch (JSONException e) {
            Log.e("ArticleStockage", "Erreur lors de la lecture du fichier articles", e);
        }

        return articles;
    }

    /**
     * Supprime le fichier des articles (ex: lors d'une déconnexion).
     */
    public void effacerTout() {
        context.deleteFile(FICHIER_ARTICLES);
    }
}