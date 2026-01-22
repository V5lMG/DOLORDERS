/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * PortailConnexionApi.java
 */
package fr.dolorders.modele;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import fr.dolorders.modele.objet.Api;
import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.utilitaire.FichierUtilitaire;

/**
 * Modèle métier dédié à l'écran de connexion.
 * <p>
 * Cette classe fait le lien entre l'interface utilisateur (PortailConnexionActivite),
 * l'objet technique réseau (Api) et le stockage local (FichierUtilitaire).
 * Elle gère la séquence logique : Login -> Stockage Token -> Récupération Profil.
 * </p>
 *
 * @author THIERRY Erwan
 */
public class PortailConnexionApi {

    private Context context;
    private Api api;

    /**
     * Interface de retour pour l'activité (Succès ou Échec de la connexion).
     */
    public interface ConnexionListener {
        void onSucces(Utilisateur utilisateur);
        void onErreur(String message);
    }

    /**
     * Interface de retour pour le logo.
     */
    public interface LogoListener {
        void onLogoRecu(Bitmap bitmap);
        void onErreur(String message);
    }

    /**
     * Constructeur.
     * @param context Contexte nécessaire pour instancier l'API et accéder aux fichiers.
     */
    public PortailConnexionApi(Context context) {
        this.context = context;
    }

    /**
     * Méthode privée pour récupérer l'instance API.
     * Si elle n'existe pas, on la crée (Singleton local).
     */
    private Api getApi() {
        if (this.api == null) {
            this.api = new Api(context);
        }
        return this.api;
    }

    /**
     * Tente une connexion au serveur Dolibarr.
     *
     * @param url L'URL de base saisie par l'utilisateur.
     * @param login L'identifiant.
     * @param password Le mot de passe.
     * @param listener Le callback pour répondre à l'activité.
     */
    public void seConnecter(String url, String login, String password, ConnexionListener listener) {

        // 1. Construction de la requête de login
        // Endpoint : /login?login=...&password=...
        String parametres = "login?login=" + login + "&password=" + password;

        getApi().executeRequestJsonObject(url, null, parametres, new Api.ApiJsonListener() {
            @Override
            public void onSuccess(JSONObject jsonObject) {
                // 2. Traitement de la réponse du login
                traiterReponseLogin(jsonObject, url, login, listener);
            }

            @Override
            public void onError(String message) {
                listener.onErreur("Échec connexion : " + message);
            }
        });
    }

    /**
     * Analyse la réponse JSON du login.
     * Si succès, sauvegarde le token et lance la récupération du profil.
     */
    private void traiterReponseLogin(JSONObject response, String url, String login, ConnexionListener listener) {
        try {
            if (response.has("success")) {
                JSONObject successObj = response.getJSONObject("success");
                int code = successObj.getInt("code");

                if (code == 200) {
                    String token = successObj.getString("token");

                    // A. SAUVEGARDE CRITIQUE
                    // On enregistre l'URL dans l'historique
                    FichierUtilitaire.sauvegarderUrlEtHistorique(context, url);
                    // On enregistre le token de façon chiffrée
                    FichierUtilitaire.stockerTokenSecurise(context, token);

                    // B. ÉTAPE SUIVANTE : Récupérer les infos de l'utilisateur
                    recupererInfosUtilisateur(url, token, login, listener);

                } else {
                    listener.onErreur("Erreur Dolibarr (Code " + code + ") : " + successObj.getString("message"));
                }
            } else {
                listener.onErreur("Réponse serveur invalide (pas de bloc success)");
            }
        } catch (JSONException e) {
            listener.onErreur("Erreur lecture JSON Login : " + e.getMessage());
        }
    }

    /**
     * Récupère les détails complets de l'utilisateur (Nom, Prénom, etc.).
     * Appelé automatiquement après un login réussi.
     */
    private void recupererInfosUtilisateur(String url, String token, String login, ConnexionListener listener) {

        // Filtre SQL pour trouver l'utilisateur par son login
        String parametres = "users?sqlfilters=(t.login:=:'" + login + "')";

        getApi().executeRequestJsonArray(url, token, parametres, new Api.ApiJsonArrayListener() {
            @Override
            public void onSuccess(JSONArray jsonArray) {
                try {
                    if (jsonArray.length() > 0) {
                        // On prend le premier résultat
                        JSONObject userJson = jsonArray.getJSONObject(0);
                        Utilisateur utilisateur = new Utilisateur(userJson);

                        // C. SAUVEGARDE IDENTITÉ (pour le mode hors-ligne)
                        FichierUtilitaire.sauvegarderIdentite(context, utilisateur.getNom(), utilisateur.getPrenom());

                        // D. VICTOIRE FINALE : On prévient l'activité
                        listener.onSucces(utilisateur);
                    } else {
                        listener.onErreur("Utilisateur introuvable dans la base après connexion.");
                    }
                } catch (JSONException e) {
                    listener.onErreur("Erreur lecture profil utilisateur.");
                }
            }

            @Override
            public void onError(String message) {
                listener.onErreur("Connexion OK mais échec récupération profil : " + message);
            }
        });
    }

    /**
     * Récupère le logo de l'entreprise via le contournement "Fichier direct".
     *
     * @param urlBase L'URL de base de l'API.
     * @param listener Callback pour l'image.
     */
    public void recupererLogo(String urlBase, LogoListener listener) {

        // Récupération du token stocké (nécessaire pour télécharger le fichier)
        String token = FichierUtilitaire.lireTokenSecurise(context);

        if (token == null) {
            listener.onErreur("Pas de token disponible");
            return;
        }

        // Construction de l'URL de téléchargement direct (Contournement droits admin)
        // On pointe vers le fichier standard "logos/logo.png"
        // Note : L'API "documents/download" renvoie un JSON { "content": "BASE64..." }
        String params = "documents/download?modulepart=mycompany&original_file=logos/logo.png";

        // On utilise executeRequestJsonObject car Dolibarr renvoie du JSON contenant le Base64, pas l'image brute directe
        getApi().executeRequestJsonObject(urlBase, token, params, new Api.ApiJsonListener() {
            @Override
            public void onSuccess(JSONObject jsonObject) {
                try {
                    if (jsonObject.has("content")) {
                        String base64Content = jsonObject.getString("content");

                        // Décodage Base64 -> Byte Array
                        byte[] imageBytes = Base64.decode(base64Content, Base64.DEFAULT);

                        // Byte Array -> Bitmap
                        Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);

                        if (bitmap != null) {
                            listener.onLogoRecu(bitmap);
                        } else {
                            listener.onErreur("Impossible de décoder l'image reçue");
                        }
                    } else {
                        listener.onErreur("Pas de contenu image dans la réponse");
                    }
                } catch (Exception e) {
                    listener.onErreur("Erreur décodage logo : " + e.getMessage());
                }
            }

            @Override
            public void onError(String message) {
                // Si erreur 404, le logo ne s'appelle peut-être pas logo.png
                if (message.contains("404")) {
                    listener.onErreur("Logo 'logo.png' introuvable sur le serveur.");
                } else {
                    listener.onErreur("Erreur téléchargement logo : " + message);
                }
            }
        });
    }
}