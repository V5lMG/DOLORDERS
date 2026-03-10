/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * SyncService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.SessionStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Service orchestreur pour la synchronisation des données avec Dolibarr.
 * Cette classe fait le pont entre :
 * L'API Distante (via Volley).
 * Le modèle de données local (Objets Java).
 * La persistance (Fichiers JSON locaux).
 * Elle gère le cycle de vie complet : Requête -> Parsing -> Sauvegarde.
 *
 * @author Erwan Thierry
 */
public class TelechargementService {

    private final Context context;
    private final ApiService apiService;
    private final ClientStockage clientStockage;
    private final ArticleStockage articleStockage;
    private final SessionStockage sessionStockage;
    private RequestQueue fileRequete;

    /**
     * Injection des dépendances nécessaires au fonctionnement du service.
     */
    public TelechargementService(Context context,
                                 ClientStockage clientStockage,
                                 ArticleStockage articleStockage,
                                 SessionStockage stockageSession) {
        this.context = context;
        this.clientStockage = clientStockage;
        this.articleStockage = articleStockage;
        this.sessionStockage = stockageSession;
        this.apiService = new ApiService(context);
    }

    /**
     * Lance la récupération asynchrone de la liste des clients.
     * <p>
     * Le processus suit ces étapes :
     * <ol>
     * <li>Vérification des identifiants (Token/URL).</li>
     * <li>Téléchargement du JSON depuis l'endpoint `/thirdparties`.</li>
     * <li>Conversion du JSON en objets {@link Client}.</li>
     * <li>Écriture dans le fichier de stockage "importé" (écrase les anciennes données).</li>
     * </ol>
     * </p>
     *
     * @param successListener Callback déclenché si tout s'est bien passé (retourne un message utilisateur).
     * @param errorListener   Callback déclenché en cas d'erreur réseau ou de parsing.
     */
    public void synchroniserClients(Response.Listener<String> successListener,
                                    Response.ErrorListener errorListener) {

        String token = sessionStockage.recupererTokenSecurise();
        String baseUrl = sessionStockage.recupererUrl();

        // Guard Clause : On arrête tout si la session est invalide
        if (token == null || baseUrl == null) {
            apiService.afficherToast(R.string.tel_msg_erreur_url);
            return;
        }

        String url = buildClientsUrl(apiService.nettoyerBaseUrl(baseUrl));
        Log.d("SYNC", "Appel URL Clients : " + url);

        // Configuration de la requête Volley
        JsonArrayRequest request = new JsonArrayRequest(
            Request.Method.GET,
            url,
            null,
            response -> {
                Log.d("SYNC", "Réponse Clients reçue, taille : " + response.length());
                try {
                    List<Client> clientsDolibarr = parserClientsDolibarr(response);
                    Log.d("SYNC", "Parsing Clients terminé : " + clientsDolibarr.size());

                    clientStockage.sauvegarderClientsImportes(clientsDolibarr);
                    Log.d("SYNC", "Sauvegarde Clients terminée");

                    if (successListener != null) {
                        successListener.onResponse("Succès : " + clientsDolibarr.size() + " clients récupérés.");
                    }

                } catch (Exception e) {
                    Log.e("SYNC", "Erreur critique lors de la sauvegarde", e);
                    apiService.afficherToast(R.string.tel_msg_erreur_ecriture);
                    if (errorListener != null) {
                        errorListener.onErrorResponse(new VolleyError(e));
                    }
                }
            },
            errorListener
        ) {
            @Override
            public Map<String, String> getHeaders() {
                return apiService.buildDolibarrHeaders(token);
            }
        };

        request.setShouldCache(false);
        getFileRequete().add(request);
    }

    /**
     * Lance la récupération asynchrone de la liste des produits/services.
     * Endpoint : /products
     */
    public void synchroniserArticles(Response.Listener<String> successListener,
                                     Response.ErrorListener errorListener) {

        String token = sessionStockage.recupererTokenSecurise();
        String baseUrl = sessionStockage.recupererUrl();

        if (token == null || baseUrl == null) {
            apiService.afficherToast(R.string.tel_msg_erreur_url);
            return;
        }

        String url = buildArticlesUrl(apiService.nettoyerBaseUrl(baseUrl));
        Log.d("SYNC", "Appel URL Articles : " + url);

        JsonArrayRequest request = new JsonArrayRequest(
            Request.Method.GET,
            url,
            null,
            response -> {
                Log.d("SYNC", "Réponse Articles reçue, taille : " + response.length());
                try {
                    List<Article> articlesDolibarr = parserArticlesDolibarr(response);
                    Log.d("SYNC", "Parsing Articles terminé : " + articlesDolibarr.size());

                    articleStockage.sauvegarderArticlesImportes(articlesDolibarr);
                    Log.d("SYNC", "Sauvegarde Articles terminée");

                    if (successListener != null) {
                        successListener.onResponse("Succès : " + articlesDolibarr.size() + " articles récupérés.");
                    }
                } catch (Exception e) {
                    Log.e("SYNC", "Erreur critique articles", e);
                    apiService.afficherToast(R.string.tel_msg_erreur_ecriture);
                    if (errorListener != null) {
                        errorListener.onErrorResponse(new VolleyError(e));
                    }
                }
            },
            errorListener
        ) {
            @Override
            public Map<String, String> getHeaders() {
                return apiService.buildDolibarrHeaders(token);
            }
        };
        request.setShouldCache(false);
        getFileRequete().add(request);
    }

    /**
     * Convertit le tableau JSON brut de Dolibarr en une liste d'objets Client utilisables.
     * Applique également des règles de validation :
     * Ignore les tiers sans nom.
     * Force l'ID local pour correspondre à l'ID serveur.
     * Ajoute les métadonnées de traçabilité (Date, Auteur).
     *
     * @param jsonArray Le corps de la réponse HTTP.
     * @return Une liste propre d'objets Client.
     */
    private List<Client> parserClientsDolibarr(JSONArray jsonArray) {
        List<Client> liste = new ArrayList<>();

        for (int i = 0; i < jsonArray.length(); i++) {
            JSONObject obj = jsonArray.optJSONObject(i);
            if (obj == null) continue;

            String nom = obj.optString("name", "").trim();
            if (nom.isEmpty()) continue;

            Client client = new Client();

            client.setId(obj.optString("id"));

            client.setNom(nom);
            client.setAdresse(obj.optString("address", ""));
            client.setCodePostal(obj.optString("zip", ""));
            client.setVille(obj.optString("town", ""));
            client.setTelephone(obj.optString("phone", ""));
            client.setMail(obj.optString("email", ""));

            liste.add(client);
        }
        return liste;
    }

    /**
     * Parse les articles reçus de Dolibarr.
     * Mappe 'price' vers 'prixHT' et 'tva_tx' vers 'tvaTx'.
     */
    private List<Article> parserArticlesDolibarr(JSONArray jsonArray) {
        List<Article> liste = new ArrayList<>();
        for (int i = 0; i < jsonArray.length(); i++) {
            JSONObject obj = jsonArray.optJSONObject(i);
            if (obj == null) continue;

            String ref = obj.optString("ref", "").trim();
            String label = obj.optString("label", "").trim();

            if (ref.isEmpty() && label.isEmpty()) continue;

            Article article = new Article();
            article.setId(obj.optString("id"));
            article.setRef(ref);
            article.setLabel(label);
            article.setPrixHT(obj.optString("price", "0"));
            article.setTvaTx(obj.optString("tva_tx", "0"));

            liste.add(article);
        }
        return liste;
    }

    /**
     * Construit l'URL complète pour l'API "Thirdparties".
     * <p>
     * Ajoute les filtres nécessaires pour optimiser la requête :
     * <ul>
     * <li>mode=1 : Récupérer uniquement les Clients (pas les prospects/fournisseurs).</li>
     * <li>sortfield/sortorder : Tri alphabétique pour une liste propre.</li>
     * </ul>
     * </p>
     */
    private String buildClientsUrl(String baseUrl) {
        return Uri.parse(baseUrl)
                  .buildUpon()
                  .appendPath("thirdparties")
                  .appendQueryParameter("mode", "1")
                  .appendQueryParameter("limit", "2500")
                  .appendQueryParameter("sortfield", "t.nom")
                  .appendQueryParameter("sortorder", "ASC")
                  .build()
                  .toString();
    }

    private String buildArticlesUrl(String baseUrl) {
        return Uri.parse(baseUrl)
                  .buildUpon()
                  .appendPath("products")
                  .appendQueryParameter("limit", "2500")
                  .appendQueryParameter("sortfield", "t.ref")
                  .appendQueryParameter("sortorder", "ASC")
                  .build()
                  .toString();
    }

    /**
     * Évite de recréer une file à chaque appel.
     */
    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(context);
        }
        return fileRequete;
    }
}