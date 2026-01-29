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
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.StockageSession;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Service orchestreur pour la synchronisation des données avec Dolibarr.
 * <p>
 * Cette classe fait le pont entre :
 * <ul>
 * <li>L'API Distante (via Volley).</li>
 * <li>Le modèle de données local (Objets Java).</li>
 * <li>La persistance (Fichiers JSON locaux).</li>
 * </ul>
 * Elle gère le cycle de vie complet : Requête -> Parsing -> Sauvegarde.
 * </p>
 *
 * @author Erwan Thierry
 */
public class SyncService {

    private final Context context;
    private final ApiService apiService;
    private final ClientStockage clientStockage;
    private final ArticleStockage articleStockage;
    private final StockageSession stockageSession;
    private RequestQueue fileRequete;

    /**
     * Injection des dépendances nécessaires au fonctionnement du service.
     */
    public SyncService(Context context,
                       ClientStockage clientStockage,
                       ArticleStockage articleStockage, // NOUVEAU
                       StockageSession stockageSession) {
        this.context = context;
        this.clientStockage = clientStockage;
        this.articleStockage = articleStockage;
        this.stockageSession = stockageSession;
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

        String token = stockageSession.recupererTokenSecurise();
        String baseUrl = stockageSession.recupererUrl();

        // Guard Clause : On arrête tout si la session est invalide
        if (token == null || baseUrl == null) {
            apiService.afficherToast("Erreur : Non connecté ou URL invalide");
            return;
        }

        String url = buildClientsUrl(apiService.nettoyerBaseUrl(baseUrl));

        // Configuration de la requête Volley
        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        List<Client> clientsDolibarr = parserClientsDolibarr(response);

                        clientStockage.sauvegarderClientsImportes(clientsDolibarr);

                        if (successListener != null) {
                            successListener.onResponse("Succès : " + clientsDolibarr.size() + " clients récupérés.");
                        }

                    } catch (Exception e) {
                        Log.e("SYNC", "Erreur critique lors de la sauvegarde", e);
                        apiService.afficherToast("Erreur lors de l'écriture des données.");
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

        String token = stockageSession.recupererTokenSecurise();
        String baseUrl = stockageSession.recupererUrl();

        if (token == null || baseUrl == null) {
            apiService.afficherToast("Erreur : Non connecté ou URL invalide");
            return;
        }

        String url = buildArticlesUrl(apiService.nettoyerBaseUrl(baseUrl));

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        List<Article> articlesDolibarr = parserArticlesDolibarr(response);
                        articleStockage.sauvegarderArticlesImportes(articlesDolibarr);

                        if (successListener != null) {
                            successListener.onResponse("Succès : " + articlesDolibarr.size() + " articles récupérés.");
                        }
                    } catch (Exception e) {
                        Log.e("SYNC", "Erreur critique articles", e);
                        apiService.afficherToast("Erreur lors de l'écriture des articles.");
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
     * <p>
     * Applique également des règles de validation :
     * <ul>
     * <li>Ignore les tiers sans nom.</li>
     * <li>Force l'ID local pour correspondre à l'ID serveur.</li>
     * <li>Ajoute les métadonnées de traçabilité (Date, Auteur).</li>
     * </ul>
     * </p>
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

            // Mapping des champs standards
            client.setNom(nom);
            client.setAdresse(obj.optString("address", ""));
            client.setCodePostal(obj.optString("zip", ""));
            client.setVille(obj.optString("town", ""));
            client.setTelephone(obj.optString("phone", ""));
            client.setMail(obj.optString("email", ""));

            // Enrichissement des métadonnées pour le suivi local
            client.setMajEffectue(1); // Flag : Provient de l'import
            client.setTmsRemontee(DateUtilitaire.getMaintenantDate());
            client.setFkUserSaisie("DOLIBARR");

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

            // On ignore les entrées corrompues qui n'ont ni ref ni label
            if (ref.isEmpty() && label.isEmpty()) continue;

            Article article = new Article();
            article.setId(obj.optString("id"));
            article.setRef(ref);
            article.setLabel(label);
            article.setPrixHT(obj.optString("price", "0"));   // Mapping important
            article.setTvaTx(obj.optString("tva_tx", "0"));  // Mapping important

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
                .appendQueryParameter("mode", "1") // Filtre Clients/Prospects
                .appendQueryParameter("limit", "2222") // Limite arbitraire de sécurité
                .appendQueryParameter("sortfield", "t.nom")
                .appendQueryParameter("sortorder", "ASC")
                .build()
                .toString();
    }

    private String buildArticlesUrl(String baseUrl) {
        return Uri.parse(baseUrl)
                .buildUpon()
                .appendPath("products")
                .appendQueryParameter("limit", "1000") // Limite raisonnable pour éviter les timeouts
                .appendQueryParameter("sortfield", "t.ref") // Tri par référence
                .appendQueryParameter("sortorder", "ASC")
                .build()
                .toString();
    }

    /**
     * Singleton Lazy-loading pour la file d'attente Volley.
     * Évite de recréer une file à chaque appel.
     */
    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(context);
        }
        return fileRequete;
    }
}