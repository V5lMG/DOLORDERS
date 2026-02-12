/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * EntrepriseService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.widget.ImageView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

import java.util.Map;

/**
 * Service API pour récupérer le logo de l'entreprise.
 * Récupère d'abord les infos du logo, puis télécharge
 * l'image via l'URL retournée.
 *
 * @author Valentin Munier-Génie
 */
public class EntrepriseService extends ApiService {

    /** Service de gestion des fichiers et tokens. */
    private final PreferenceService preferenceService;

    /** File de requêtes Volley pour les appels réseau. */
    private RequestQueue fileRequete;

    /**
     * Callback pour la récupération du logo entreprise.
     */
    public interface RappelLogo {

        /**
         * Appelé lorsque le logo est récupéré.
         *
         * @param bitmap image du logo
         */
        void enSucces(Bitmap bitmap);

        /**
         * Appelé lorsque la récupération échoue.
         *
         * @param message message d'erreur lisible
         */
        void enErreur(String message);
    }

    /**
     * Construit le service avec un contexte applicatif.
     *
     * @param context contexte Android
     */
    public EntrepriseService(Context context) {
        super(context.getApplicationContext());
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Retourne la file de requêtes, initialisée au besoin.
     *
     * @return RequestQueue Volley
     */
    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }
        return fileRequete;
    }

    /**
     * Récupère le logo de l'entreprise via l'API.
     *
     * @param rappel callback succès/erreur
     */
    public void recupererLogoEntreprise(RappelLogo rappel) {
        // Récupération via le service injecté
        String baseUrl = preferenceService.getUrlCourante();
        String token = preferenceService.getToken();

        boolean prerequisOk = verifierPrerequis(baseUrl, token);

        if (prerequisOk) {
            envoyerRequeteInfoLogo(baseUrl, token, rappel);
        } else {
            if (rappel != null) {
                rappel.enErreur("URL ou token manquant.");
            }
        }
    }

    /**
     * Vérifie la présence et le contenu de l'URL et du token.
     *
     * @param baseUrl base de l'API
     * @param token token d'authentification
     * @return true si les prérequis sont valides
     */
    private boolean verifierPrerequis(String baseUrl, String token) {

        boolean ok = true;

        if (baseUrl == null) {
            ok = false;
        } else if (baseUrl.trim().isEmpty()) {
            ok = false;
        } else if (token == null) {
            ok = false;
        } else if (token.trim().isEmpty()) {
            ok = false;
        }

        return ok;
    }

    /**
     * Envoie la requête JSON qui retourne les infos du logo.
     *
     * @param baseUrl base de l'API
     * @param token token d'authentification
     * @param rappel callback succès/erreur
     */
    private void envoyerRequeteInfoLogo(String baseUrl, String token, RappelLogo rappel) {

        String urlInfo = buildUrlInfoLogo(baseUrl);

        JsonObjectRequest requeteInfo = new JsonObjectRequest(
                Request.Method.GET,
                urlInfo,
                null,
                response -> traiterReponseInfoLogo(baseUrl, token, response, rappel),
                error -> notifierErreurInfoLogo(error, rappel)
        ) {
            @Override
            public Map<String, String> getHeaders() {
                return buildDolibarrHeaders(token);
            }
        };

        requeteInfo.setShouldCache(false);
        getFileRequete().add(requeteInfo);
    }

    /**
     * Notifie une erreur lors de la récupération des infos.
     *
     * @param error erreur Volley
     * @param rappel callback
     */
    private void notifierErreurInfoLogo(com.android.volley.VolleyError error, RappelLogo rappel) {

        String message = messageLisibleVolley(
                "Impossible de récupérer le logo.",
                error
        );

        if (rappel != null) {
            rappel.enErreur(message);
        }
    }

    /**
     * Construit l'URL de l'endpoint d'info du logo.
     *
     * @param baseUrl base de l'API
     * @return URL complète de l'endpoint
     */
    private String buildUrlInfoLogo(String baseUrl) {

        String url = nettoyerBaseUrl(baseUrl);

        return Uri.parse(url)
                  .buildUpon()
                  .appendPath("dolcustomersapi")
                  .appendPath("logo_entreprise_info")
                  .build()
                  .toString();
    }

    /**
     * Extrait l'URL de l'image depuis la réponse JSON.
     *
     * @param baseUrl base de l'API
     * @param token token d'authentification
     * @param response JSON de réponse
     * @param rappel callback
     */
    private void traiterReponseInfoLogo(String baseUrl, String token,
                                        JSONObject response, RappelLogo rappel) {

        String viewImageUrl = "";
        boolean ok = true;

        if (response != null) {
            viewImageUrl = response.optString("viewimage_url", "");
            if (viewImageUrl.isEmpty()) {
                ok = false;
            }
        } else {
            ok = false;
        }

        if (ok) {
            telechargerLogo(baseUrl, token, viewImageUrl, rappel);
        } else {
            if (rappel != null) {
                rappel.enErreur("Logo non disponible.");
            }
        }
    }

    /**
     * Télécharge l'image du logo via l'URL fournie.
     *
     * @param baseUrl base de l'API
     * @param token token d'authentification
     * @param viewImageUrl chemin/URL image côté Dolibarr
     * @param rappel callback succès/erreur
     */
    private void telechargerLogo(String baseUrl, String token,
                                 String viewImageUrl, RappelLogo rappel) {

        String urlImage = buildUrlImage(baseUrl, viewImageUrl);

        ImageRequest requeteImage = new ImageRequest(
                urlImage,
                bitmap -> notifierSuccesLogo(bitmap, rappel),
                0,
                0,
                ImageView.ScaleType.CENTER_INSIDE,
                Bitmap.Config.ARGB_8888,
                error -> notifierErreurImageLogo(error, rappel)
        ) {
            @Override
            public Map<String, String> getHeaders() {
                return buildDolibarrHeaders(token);
            }
        };

        requeteImage.setShouldCache(true);
        getFileRequete().add(requeteImage);
    }

    /**
     * Notifie une erreur lors du téléchargement de l'image.
     *
     * @param error erreur Volley
     * @param rappel callback
     */
    private void notifierErreurImageLogo(VolleyError error, RappelLogo rappel) {

        String message = messageLisibleVolley(
                "Impossible de charger le logo.",
                error
        );

        if (rappel != null) {
            rappel.enErreur(message);
        }
    }

    /**
     * Notifie le callback si le bitmap est valide.
     *
     * @param bitmap image téléchargée
     * @param rappel callback
     */
    private void notifierSuccesLogo(Bitmap bitmap, RappelLogo rappel) {

        boolean ok = true;

        if (bitmap == null) {
            ok = false;
        }

        if (ok) {
            if (rappel != null) {
                rappel.enSucces(bitmap);
            }
        } else {
            if (rappel != null) {
                rappel.enErreur("Logo vide.");
            }
        }
    }

    /**
     * Retire le suffixe d'index API pour obtenir la racine.
     *
     * @param baseUrl base de l'API
     * @return URL racine Dolibarr
     */
    private String retirerApiIndex(String baseUrl) {

        String urlCorrigee = "";

        if (baseUrl != null) {
            if (baseUrl.contains("/htdocs/api/index.php")) {
                urlCorrigee = baseUrl.replace("/htdocs/api/index.php", "");
            } else {
                urlCorrigee = nettoyerBaseUrl(baseUrl);
            }
        }

        return urlCorrigee;
    }

    /**
     * Construit l'URL complète de l'image à télécharger.
     *
     * @param baseUrl base de l'API
     * @param viewImageUrl chemin/URL image côté Dolibarr
     * @return URL complète du logo
     */
    private String buildUrlImage(String baseUrl, String viewImageUrl) {

        String urlComplete = "";
        String racineDolibarr = retirerApiIndex(baseUrl);

        if (viewImageUrl != null) {
            urlComplete = racineDolibarr + viewImageUrl;
        } else {
            urlComplete = racineDolibarr;
        }

        return urlComplete;
    }
}
