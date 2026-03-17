/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * TelechargementService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.JsonReader;
import android.util.JsonToken;
import android.util.Log;

import com.android.volley.Response;
import com.android.volley.VolleyError;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.SessionStockage;

/**
 * Service orchestrant la synchronisation des donnees avec Dolibarr.
 * Utilise la lecture en flux (Streaming) pour eviter les OutOfMemoryError.
 *
 * @author Erwan Thierry
 */
public class TelechargementService {

    /** Tag utilise pour les messages de log du service. */
    private static final String TAG = "TelechargementService";

    /** Service gérant les appels API generiques. */
    private final ApiService apiService;

    /** Service gérant l'enregistrement local des clients. */
    private final ClientStockage clientStockage;

    /** Service gérant l'enregistrement local des articles. */
    private final ArticleStockage articleStockage;

    /** Service permettant d'acceder aux parametres de session. */
    private final SessionStockage sessionStockage;

    /** Service permettant d'afficher des pop-ups. */
    private final NotificationService notificationService;

    /**
     * Le contexte de l'application.
     */
    private final Context appContext;

    /** Gestionnaire pour renvoyer les resultats sur le thread principal UI. */
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    /**
     * Initialise le service de telechargement avec ses dependances.
     *
     * @param context Contexte Android pour instancier les sous-services
     * @param clientStockage Service de stockage pour les clients
     * @param articleStockage Service de stockage pour les articles
     * @param sessionStockage Service pour recuperer URL et Token
     */
    public TelechargementService(Context context,
                                 ClientStockage clientStockage,
                                 ArticleStockage articleStockage,
                                 SessionStockage sessionStockage) {
        this.appContext = context;
        this.apiService = new ApiService(context);
        this.notificationService = new NotificationService(context);
        this.clientStockage = clientStockage;
        this.articleStockage = articleStockage;
        this.sessionStockage = sessionStockage;
    }

    /**
     * Declenche le processus de telechargement des clients depuis Dolibarr.
     * L'execution se fait de maniere asynchrone sur un thread separe.
     *
     * @param success Ecouteur appele en cas de reussite
     * @param error Ecouteur appele si une erreur survient
     */
    public void synchroniserClients(Response.Listener<String> success,
                                    Response.ErrorListener error) {
        String token = sessionStockage.recupererTokenSecurise();
        String baseUrl = sessionStockage.recupererUrl();

        if (token == null || baseUrl == null) {
            notificationService.afficherToast(R.string.tel_msg_erreur_url);
            return;
        }

        String url = buildClientsUrl(apiService.nettoyerBaseUrl(baseUrl));

        new Thread(() -> {
            try {
                List<Client> clients = telechargerClientsEnFlux(url, token);
                clientStockage.sauvegarderClientsImportes(clients);

                uiHandler.post(() -> {
                    if (success != null) {
                        success.onResponse("Succès : " + clients.size()
                                + " clients.");
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Erreur flux clients", e);
                uiHandler.post(() -> {
                    if (e.getMessage() != null && e.getMessage().contains("404")) {
                        if (success != null) {
                            success.onResponse("Succès : 0 clients.");
                        }
                    } else if (e.getMessage() != null && e.getMessage().contains("403")) {
                        if (error != null) {
                            error.onErrorResponse(new VolleyError(appContext.getString(R.string.tel_msg_erreur_403_clients)));
                        }
                    } else if (e.getMessage() != null && e.getMessage().contains("401")) {
                        if (error != null) {
                            error.onErrorResponse(new VolleyError(appContext.getString(R.string.tel_msg_erreur_401_clients)));
                        }
                    } else {
                        if (error != null) {
                            error.onErrorResponse(new VolleyError(e.getMessage()));
                        }
                    }
                });
            }
        }).start();
    }

    /**
     * Declenche le processus de telechargement des articles depuis Dolibarr.
     * L'execution se fait de maniere asynchrone sur un thread separe.
     *
     * @param success Ecouteur appele en cas de reussite
     * @param error Ecouteur appele si une erreur survient
     */
    public void synchroniserArticles(Response.Listener<String> success,
                                     Response.ErrorListener error) {
        String token = sessionStockage.recupererTokenSecurise();
        String baseUrl = sessionStockage.recupererUrl();

        if (token == null || baseUrl == null) {
            notificationService.afficherToast(R.string.tel_msg_erreur_url);
            return;
        }

        String url = buildArticlesUrl(apiService.nettoyerBaseUrl(baseUrl));

        new Thread(() -> {
            try {
                List<Article> articles = telechargerArticlesEnFlux(url, token);
                articleStockage.sauvegarderArticlesImportes(articles);

                uiHandler.post(() -> {
                    if (success != null) {
                        success.onResponse("Succès : " + articles.size()
                                + " articles.");
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Erreur flux articles", e);
                uiHandler.post(() -> {
                    // Si l'erreur est un 404 (pas d'articles), on considère que c'est un succès avec 0 article.
                    if (e.getMessage() != null && e.getMessage().contains("404")) {
                        if (success != null) {
                            success.onResponse("Succès : 0 articles.");
                        }
                    } else if (e.getMessage() != null && e.getMessage().contains("403")) {
                        if (error != null) {
                            error.onErrorResponse(new VolleyError(appContext.getString(R.string.tel_msg_erreur_403_articles)));
                        }
                    } else if (e.getMessage() != null && e.getMessage().contains("401")) {
                        if (error != null) {
                            error.onErrorResponse(new VolleyError(appContext.getString(R.string.tel_msg_erreur_401_articles)));
                        }
                    } else {
                        if (error != null) {
                            error.onErrorResponse(new VolleyError(e.getMessage()));
                        }
                    }
                });
            }
        }).start();
    }

    /**
     * Lit et parse le JSON recu du reseau à la volee pour eviter la
     * surcharge de la memoire (utilisation du flux).
     *
     * @param urlStr URL d'appel de l'API tiers
     * @param token Clef de securite API
     * @return Liste des clients generes
     * @throws Exception Si erreur reseau ou de formatage JSON
     */
    private List<Client> telechargerClientsEnFlux(String urlStr, String token)
            throws Exception {

        List<Client> liste = new ArrayList<>();
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestProperty("DOLAPIKEY", token);
        conn.setRequestProperty("Accept", "application/json");
        
        int responseCode = conn.getResponseCode();
        if (responseCode == 404) {
             throw new Exception("404");
        } else if (responseCode == 403) {
             throw new Exception("403");
        } else if (responseCode == 401) {
             throw new Exception("401");
        }

        try (InputStream in = conn.getInputStream();
             InputStreamReader isr = new InputStreamReader(in,
                     StandardCharsets.UTF_8);
             JsonReader reader = new JsonReader(isr)) {

            reader.beginArray();
            while (reader.hasNext()) {
                liste.add(lireClient(reader));
            }
            reader.endArray();
        } finally {
            conn.disconnect();
        }
        return liste;
    }

    /**
     * Extrait les informations d'un seul client depuis le flux JSON.
     *
     * @param reader Lecteur JSON connecte au flux
     * @return Un objet Client instancie
     * @throws Exception Si erreur de parsing sur l'objet
     */
    private Client lireClient(JsonReader reader) throws Exception {
        Client c = new Client();
        reader.beginObject();

        while (reader.hasNext()) {
            String name = reader.nextName();

            if (reader.peek() == JsonToken.NULL) {
                reader.skipValue();
                continue;
            }

            if ("id".equals(name)) {
                c.setId(reader.nextString());
            } else if ("name".equals(name)) {
                c.setNom(reader.nextString().trim());
            } else if ("address".equals(name)) {
                c.setAdresse(reader.nextString());
            } else if ("zip".equals(name)) {
                c.setCodePostal(reader.nextString());
            } else if ("town".equals(name)) {
                c.setVille(reader.nextString());
            } else if ("phone".equals(name)) {
                c.setTelephone(reader.nextString());
            } else if ("email".equals(name)) {
                c.setMail(reader.nextString());
            } else {
                reader.skipValue();
            }
        }

        reader.endObject();
        return c;
    }

    /**
     * Lit et parse le JSON recu des articles depuis le reseau.
     *
     * @param urlStr URL d'appel de l'API articles
     * @param token Clef de securite API
     * @return Liste des articles recuperes
     * @throws Exception En cas d'erreur de flux ou de connexion
     */
    private List<Article> telechargerArticlesEnFlux(String urlStr, String token)
            throws Exception {

        List<Article> liste = new ArrayList<>();
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestProperty("DOLAPIKEY", token);
        conn.setRequestProperty("Accept", "application/json");

        int responseCode = conn.getResponseCode();
        if (responseCode == 404) {
             throw new Exception("404");
        } else if (responseCode == 403) {
             throw new Exception("403");
        } else if (responseCode == 401) {
             throw new Exception("401");
        }

        try (InputStream in = conn.getInputStream();
             InputStreamReader isr = new InputStreamReader(in,
                     StandardCharsets.UTF_8);
             JsonReader reader = new JsonReader(isr)) {

            reader.beginArray();
            while (reader.hasNext()) {
                liste.add(lireArticle(reader));
            }
            reader.endArray();
        } finally {
            conn.disconnect();
        }
        return liste;
    }

    /**
     * Cree un objet Article en extrayant ses valeurs du flux.
     *
     * @param reader Lecteur JSON au niveau de l'objet
     * @return Un objet Article
     * @throws Exception Si le champ n'est pas conforme au format attendu
     */
    private Article lireArticle(JsonReader reader) throws Exception {
        Article a = new Article();
        reader.beginObject();

        while (reader.hasNext()) {
            String name = reader.nextName();

            if (reader.peek() == JsonToken.NULL) {
                reader.skipValue();
                continue;
            }

            if ("id".equals(name)) {
                a.setId(reader.nextString());
            } else if ("ref".equals(name)) {
                a.setRef(reader.nextString().trim());
            } else if ("label".equals(name)) {
                a.setLabel(reader.nextString().trim());
            } else if ("price".equals(name)) {
                a.setPrixHT(reader.nextString());
            } else if ("tva_tx".equals(name)) {
                a.setTvaTx(reader.nextString());
            } else {
                reader.skipValue();
            }
        }

        reader.endObject();
        return a;
    }

    /**
     * Prepare l'URL pour la recuperation des clients en filtrant les
     * donnees utiles pour reduire le volume de transfert.
     *
     * @param baseUrl Base de l'URL de l'instance Dolibarr
     * @return L'URL de l'API formattee
     */
    private String buildClientsUrl(String baseUrl) {
        return Uri.parse(baseUrl).buildUpon()
                  .appendPath("thirdparties")
                  .appendQueryParameter("mode", "1")
                  .appendQueryParameter("fields", "id,name,address,zip,town,phone,email")
                  .appendQueryParameter("limit", "2500")
                  .appendQueryParameter("sortfield", "t.nom")
                  .appendQueryParameter("sortorder", "ASC")
                  .build().toString();
    }

    /**
     * Prepare l'URL pour la requete des articles avec les criteres
     * de filtrage adaptes.
     *
     * @param baseUrl Base de l'URL de l'instance Dolibarr
     * @return L'URL finalisee avec les arguments GET
     */
    private String buildArticlesUrl(String baseUrl) {
        return Uri.parse(baseUrl).buildUpon()
                  .appendPath("products")
                  .appendQueryParameter("fields", "id,ref,label,price,tva_tx")
                  .appendQueryParameter("limit", "2500")
                  .appendQueryParameter("sortfield", "t.ref")
                  .appendQueryParameter("sortorder", "ASC")
                  .build().toString();
    }
}