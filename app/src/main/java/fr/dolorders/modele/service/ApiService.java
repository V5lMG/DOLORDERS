package fr.dolorders.modele.service;

import android.content.Context;
import android.widget.Toast;

import com.android.volley.VolleyError;

import java.util.HashMap;
import java.util.Map;

public class ApiService {

    protected final Context appContext;

    public ApiService(Context context) {
        this.appContext = context;
    }

    protected String nettoyerBaseUrl(String baseUrl) {

        String urlNettoyee = "";

        if (baseUrl != null) {
            if (baseUrl.endsWith("/")) {
                urlNettoyee = baseUrl.substring(0, baseUrl.length() - 1);
            } else {
                urlNettoyee = baseUrl;
            }
        }

        return urlNettoyee;
    }

    protected Map<String, String> buildDolibarrHeaders(String token) {

        Map<String, String> headers = new HashMap<>();

        headers.put("Accept", "application/json");
        headers.put("DOLAPIKEY", token);

        return headers;
    }

    public String messageLisibleVolley(String prefix, VolleyError error) {

        String messageUtilisateur = prefix;

        if (error != null) {
            if (error.networkResponse != null) {
                int code = error.networkResponse.statusCode;

                if (code == 401 || code == 403) {
                    messageUtilisateur = "Identifiant ou mot de passe incorrect.";
                } else if (code >= 500) {
                    messageUtilisateur = "Serveur indisponible. Réessayez plus tard.";
                } else {
                    messageUtilisateur = prefix + " (HTTP " + code + ")";
                }
            } else {
                messageUtilisateur = "Problème réseau. Vérifiez votre connexion et l’URL de l’API.";
            }
        }

        return messageUtilisateur;
    }

    protected void afficherToast(String message) {
        if (message != null) {
            Toast.makeText(appContext, message, Toast.LENGTH_LONG).show();
        }
    }
}
