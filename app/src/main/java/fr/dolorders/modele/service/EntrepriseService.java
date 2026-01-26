package fr.dolorders.modele.service;

import static fr.dolorders.utilitaire.SecuriteToken.lireTokenSecurise;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.widget.ImageView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

import java.util.Map;

import fr.dolorders.utilitaire.FichierUtilitaire;

public class EntrepriseService extends ApiService {

    private RequestQueue fileRequete;

    public interface RappelLogo {
        void enSucces(Bitmap bitmap);
        void enErreur(String message);
    }

    public EntrepriseService(Context context) {
        super(context.getApplicationContext());
    }

    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }
        return fileRequete;
    }

    public void recupererLogoEntreprise(RappelLogo rappel) {

        String baseUrl = FichierUtilitaire.getUrlCourante(appContext);
        String token = lireTokenSecurise(appContext);

        boolean prerequisOk = verifierPrerequis(baseUrl, token);

        if (prerequisOk) {
            envoyerRequeteInfoLogo(baseUrl, token, rappel);
        } else {
            if (rappel != null) {
                rappel.enErreur("URL ou token manquant.");
            }
        }
    }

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

    private void notifierErreurInfoLogo(com.android.volley.VolleyError error, RappelLogo rappel) {

        String message = messageLisibleVolley("Impossible de récupérer le logo.", error);

        if (rappel != null) {
            rappel.enErreur(message);
        }
    }

    private String buildUrlInfoLogo(String baseUrl) {

        String url = nettoyerBaseUrl(baseUrl);

        return Uri.parse(url)
                .buildUpon()
                .appendPath("dolcustomersapi")
                .appendPath("logo_entreprise_info")
                .build()
                .toString();
    }

    private void traiterReponseInfoLogo(String baseUrl, String token, JSONObject response, RappelLogo rappel) {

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

    private void telechargerLogo(String baseUrl, String token, String viewImageUrl, RappelLogo rappel) {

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

    private void notifierErreurImageLogo(com.android.volley.VolleyError error, RappelLogo rappel) {

        String message = messageLisibleVolley("Impossible de charger le logo.", error);

        if (rappel != null) {
            rappel.enErreur(message);
        }
    }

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
