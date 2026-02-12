/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * PreferenceService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Set;

import fr.dolorders.utilitaire.CryptoUtilitaire;

/**
 * Service centralisant la persistance des données locales.
 * Ce service agit comme une façade pour toutes les opérations de stockage :
 * 1. Fichiers internes (JSON brut importé/exporté).
 * 2. Préférences partagées standards (URL, Historique, Identité).
 * 3. Préférences sécurisées (Token de session chiffré).
 *
 * @author Erwan Thierry
 * @author Valentin Munier-Génie
 */
public class PreferenceService {

    // Nom du fichier de préférences unique
    private static final String PREFS_NAME = "DolOrdersPrefs";

    // Clés de stockage pour les préférences
    private static final String KEY_URL_LIST = "url_list";
    private static final String KEY_CURRENT_URL = "current_url";
    private static final String KEY_USER_NOM = "user_nom";
    private static final String KEY_USER_PRENOM = "user_prenom";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_TOKEN_CHIFFRE = "api_token_enc";
    private static final String KEY_DERNIERE_SYNCHRO = "derniere_synchro";

    /** Contexte de l'application. */
    private final Context context;

    /**
     * Initialise le service de fichiers.
     * Le contexte est converti en ApplicationContext pour éviter
     * les fuites de mémoire liées au cycle de vie des activités.
     *
     * @param context Contexte Android
     */
    public PreferenceService(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Lit le contenu textuel d'un fichier du stockage interne.
     * Retourne une chaîne vide si le fichier n'existe pas ou en cas d'erreur.
     *
     * @param nomFichier Nom du fichier à lire
     * @return Le contenu du fichier ou une chaîne vide
     * @throws IOException En cas d'erreur de lecture (hors fichier inexistant)
     */
    public String lireFichier(String nomFichier) throws IOException {
        String contenu = "";
        try {
            FileInputStream flux = context.openFileInput(nomFichier);
            BufferedReader br = new BufferedReader(new InputStreamReader(flux));
            StringBuilder sb = new StringBuilder();
            String ligne = br.readLine();
            while (ligne != null) {
                sb.append(ligne);
                ligne = br.readLine();
            }
            flux.close();
            contenu = sb.toString();
        } catch (FileNotFoundException e) {
            contenu = "";
        }
        return contenu;
    }

    /**
     * Écrit ou écrase un contenu dans un fichier du stockage interne.
     * Le fichier est créé en mode privé (accessible uniquement par l'application).
     *
     * @param nomFichier Nom du fichier cible
     * @param contenu Données textuelles à écrire
     * @throws IOException En cas d'erreur d'écriture
     */
    public void ecrireFichier(String nomFichier, String contenu) throws IOException {
        FileOutputStream fichier = context.openFileOutput(nomFichier, Context.MODE_PRIVATE);
        fichier.write(contenu.getBytes());
        fichier.close();
    }

    /**
     * Sauvegarde l'URL courante et l'ajoute à l'historique sans doublon.
     *
     * @param url Nouvelle URL validée
     */
    public void sauvegarderUrlEtHistorique(String url) {
        SharedPreferences prefs = getPrefs();
        SharedPreferences.Editor editor = prefs.edit();

        editor.putString(KEY_CURRENT_URL, url);

        Set<String> setUrls = prefs.getStringSet(KEY_URL_LIST, new HashSet<>());
        Set<String> nouveauSet = new HashSet<>(setUrls);

        if (!nouveauSet.contains(url)) {
            nouveauSet.add(url);
            editor.putStringSet(KEY_URL_LIST, nouveauSet);
        }
        editor.apply();
    }

    /**
     * Récupère la dernière URL configurée.
     *
     * @return L'URL ou null si aucune n'est définie
     */
    public String getUrlCourante() {
        return getPrefs().getString(KEY_CURRENT_URL, null);
    }

    /**
     * Récupère la liste complète des URLs précédemment utilisées.
     *
     * @return Un ensemble d'URLs (jamais null, vide par défaut)
     */
    public Set<String> getHistoriqueUrls() {
        return getPrefs().getStringSet(KEY_URL_LIST, new HashSet<>());
    }

    /**
     * Enregistre l'identité de l'utilisateur connecté.
     *
     * @param nom Nom de famille
     * @param prenom Prénom
     */
    public void sauvegarderIdentite(String nom, String prenom, int id) {
        getPrefs().edit()
                  .putString(KEY_USER_NOM, nom)
                  .putString(KEY_USER_PRENOM, prenom)
                  .putInt(KEY_USER_ID, id)
                  .apply();
    }

    /**
     * Retourne le nom de l'utilisateur.
     *
     * @return Le nom ou une chaîne vide
     */
    public String getNom() {
        return getPrefs().getString(KEY_USER_NOM, "");
    }

    /**
     * Retourne le prénom de l'utilisateur.
     *
     * @return Le prénom ou une chaîne vide
     */
    public String getPrenom() {
        return getPrefs().getString(KEY_USER_PRENOM, "");
    }

    /**
     * Construit le nom complet de l'utilisateur.
     *
     * @return nom complet "Nom Prénom", ou vide si absent
     */
    public String getNomPrenomUtilisateur() {
        String prenom = getPrenom();
        String nom = getNom();

        boolean aDuContenu = (!prenom.isEmpty() || !nom.isEmpty());

        String resultat = "";
        if (aDuContenu) {
            resultat = nom + " " + prenom;
        }

        return resultat;
    }

    /**
     * Retourne l'id de l'utilisateur.
     *
     * @return L'id ou une chaîne vide
     */
    public int getUtilisateurId() {
        return getPrefs().getInt(KEY_USER_ID, 0);
    }

    /**
     * Supprime les données d'identité (utilisé lors de la déconnexion).
     */
    public void effacerIdentite() {
        getPrefs().edit()
                  .remove(KEY_USER_NOM)
                  .remove(KEY_USER_PRENOM)
                  .apply();
    }

    /**
     * Chiffre le token API et le sauvegarde dans les préférences.
     * Utilise CryptoUtilitaire pour le chiffrement AES via le Keystore.
     *
     * @param token Le token en clair
     */
    public void sauvegarderToken(String token) {
        if (token != null && !token.isEmpty()) {
            String tokenChiffre = CryptoUtilitaire.chiffrer(token);
            if (tokenChiffre != null) {
                getPrefs().edit()
                          .putString(KEY_TOKEN_CHIFFRE, tokenChiffre)
                          .apply();
            }
        }
    }

    /**
     * Récupère le token chiffré et le déchiffre à la volée.
     *
     * @return Le token en clair ou null si absent/erreur
     */
    public String getToken() {
        String tokenChiffre = getPrefs().getString(KEY_TOKEN_CHIFFRE, null);

        if (tokenChiffre == null) {
            return null;
        }

        return CryptoUtilitaire.dechiffrer(tokenChiffre);
    }

    /**
     * Supprime le token de session.
     */
    public void effacerToken() {
        getPrefs().edit()
                  .remove(KEY_TOKEN_CHIFFRE)
                  .apply();
    }

    /**
     * Sauvegarde la date de la dernière synchronisation réussie dans les préférences.
     *
     * @param date La date formatée à stocker.
     */
    public void sauvegarderDerniereSynchro(String date) {
        getPrefs().edit()
                .putString(KEY_DERNIERE_SYNCHRO, date)
                .apply();
    }

    /**
     * Récupère la date de la dernière synchronisation enregistrée.
     *
     * @return La date formatée ou null si aucune synchronisation n'a été effectuée.
     */
    public String getDerniereSynchro() {
        return getPrefs().getString(KEY_DERNIERE_SYNCHRO, null);
    }

    /**
     * Helper privé pour obtenir l'instance SharedPreferences.
     * Configure l'accès en mode privé sur le fichier unique de l'app.
     *
     * @return L'instance SharedPreferences
     */
    private SharedPreferences getPrefs() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}