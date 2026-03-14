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
 * Service centralisant la persistance des donnees locales.
 * Agit comme une facade pour les fichiers et les preferences.
 *
 * @author Erwan Thierry
 * @author Valentin Munier-Génie
 */
public class PreferenceService {

    /** Nom du fichier de preferences unique. */
    private static final String PREFS_NAME = "DolOrdersPrefs";

    /** Cle pour l'historique des URL. */
    private static final String KEY_URL_LIST = "url_list";

    /** Cle pour l'URL courante. */
    private static final String KEY_CURRENT_URL = "current_url";

    /** Cle pour le nom de l'utilisateur. */
    private static final String KEY_USER_NOM = "user_nom";

    /** Cle pour le prenom de l'utilisateur. */
    private static final String KEY_USER_PRENOM = "user_prenom";

    /** Cle pour l'ID de l'utilisateur. */
    private static final String KEY_USER_ID = "user_id";

    /** Cle pour le token de session chiffre. */
    private static final String KEY_TOKEN_CHIFFRE = "api_token_enc";

    /** Cle pour la date de la derniere synchro. */
    private static final String KEY_DERNIERE_SYNCHRO = "derniere_synchro";

    /** Contexte de l'application. */
    private final Context context;

    /**
     * Initialise le service de fichiers via le contexte applicatif.
     *
     * @param context Contexte Android
     */
    public PreferenceService(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Lit le contenu textuel d'un fichier du stockage interne.
     *
     * @param nomFichier Nom du fichier a lire
     * @return Le contenu du fichier ou une chaine vide
     * @throws IOException En cas d'erreur de lecture
     */
    public String lireFichier(String nomFichier) throws IOException {
        String contenu;
        try {
            FileInputStream flux = context.openFileInput(nomFichier);
            InputStreamReader isr = new InputStreamReader(flux);
            BufferedReader br = new BufferedReader(isr);
            StringBuilder sb = new StringBuilder();

            String ligne = br.readLine();
            while (ligne != null) {
                sb.append(ligne);
                ligne = br.readLine();
            }
            flux.close();
            contenu = sb.toString();
        } catch (FileNotFoundException e) {
            contenu = ""; // Retourne une chaine vide si le fichier n'existe pas
        }
        return contenu;
    }

    /**
     * Ecrit ou ecrase un contenu dans un fichier du stockage interne.
     *
     * @param nomFichier Nom du fichier cible
     * @param contenu Donnees textuelles a ecrire
     * @throws IOException En cas d'erreur d'ecriture
     */
    public void ecrireFichier(
            String nomFichier, String contenu) throws IOException {
        int mode = Context.MODE_PRIVATE;
        FileOutputStream fichier = context.openFileOutput(nomFichier, mode);
        fichier.write(contenu.getBytes());
        fichier.close();
    }

    /**
     * Sauvegarde l'URL courante et l'ajoute a l'historique sans doublon.
     *
     * @param url Nouvelle URL validee
     */
    public void sauvegarderUrlEtHistorique(String url) {
        SharedPreferences prefs = getPrefs();
        SharedPreferences.Editor editor = prefs.edit();

        editor.putString(KEY_CURRENT_URL, url);

        Set<String> setDefaut = new HashSet<>();
        Set<String> setUrls = prefs.getStringSet(KEY_URL_LIST, setDefaut);
        Set<String> nouveauSet = new HashSet<>(setUrls);

        if (!nouveauSet.contains(url)) {
            nouveauSet.add(url);
            editor.putStringSet(KEY_URL_LIST, nouveauSet);
        }
        editor.apply();
    }

    /**
     * Recupere la derniere URL configuree.
     *
     * @return L'URL ou null si aucune n'est definie
     */
    public String getUrlCourante() {
        return getPrefs().getString(KEY_CURRENT_URL, null);
    }

    /**
     * Recupere la liste complete des URLs precedemment utilisees.
     *
     * @return Un ensemble d'URLs (jamais null, vide par defaut)
     */
    public Set<String> getHistoriqueUrls() {
        return getPrefs().getStringSet(KEY_URL_LIST, new HashSet<>());
    }

    /**
     * Enregistre l'identite de l'utilisateur connecte.
     *
     * @param nom Nom de famille
     * @param prenom Prenom
     * @param id Identifiant technique
     */
    public void sauvegarderIdentite(String nom, String prenom, int id) {
        SharedPreferences.Editor ed = getPrefs().edit();
        ed.putString(KEY_USER_NOM, nom);
        ed.putString(KEY_USER_PRENOM, prenom);
        ed.putInt(KEY_USER_ID, id);
        ed.apply();
    }

    /**
     * Retourne le nom de l'utilisateur.
     *
     * @return Le nom ou une chaine vide
     */
    public String getNom() {
        return getPrefs().getString(KEY_USER_NOM, "");
    }

    /**
     * Retourne le prenom de l'utilisateur.
     *
     * @return Le prenom ou une chaine vide
     */
    public String getPrenom() {
        return getPrefs().getString(KEY_USER_PRENOM, "");
    }

    /**
     * Construit le nom complet de l'utilisateur.
     *
     * @return Nom complet "Nom Prenom", ou vide si absent
     */
    public String getNomPrenomUtilisateur() {
        String prenom = getPrenom();
        String nom = getNom();
        String resultat = "";

        boolean aDuContenu = (!prenom.isEmpty() || !nom.isEmpty());

        if (aDuContenu) {
            resultat = nom + " " + prenom;
        }

        return resultat;
    }

    /**
     * Retourne l'id de l'utilisateur.
     *
     * @return L'id ou 0 par defaut
     */
    public int getUtilisateurId() {
        return getPrefs().getInt(KEY_USER_ID, 0);
    }

    /**
     * Supprime les donnees d'identite.
     */
    public void effacerIdentite() {
        SharedPreferences.Editor ed = getPrefs().edit();
        ed.remove(KEY_USER_NOM);
        ed.remove(KEY_USER_PRENOM);
        ed.apply();
    }

    /**
     * Chiffre le token API et le sauvegarde dans les preferences.
     *
     * @param token Le token en clair
     */
    public void sauvegarderToken(String token) {
        if (token != null && !token.isEmpty()) {
            String tokenChiffre = CryptoUtilitaire.chiffrer(token);
            if (tokenChiffre != null) {
                SharedPreferences.Editor ed = getPrefs().edit();
                ed.putString(KEY_TOKEN_CHIFFRE, tokenChiffre);
                ed.apply();
            }
        }
    }

    /**
     * Recupere le token chiffre et le dechiffre a la volee.
     *
     * @return Le token en clair ou null si absent/erreur
     */
    public String getToken() {
        String resultat = null;
        String chiffre = getPrefs().getString(KEY_TOKEN_CHIFFRE, null);

        if (chiffre != null) {
            resultat = CryptoUtilitaire.dechiffrer(chiffre);
        }

        return resultat;
    }

    /**
     * Supprime le token de session.
     */
    public void effacerToken() {
        SharedPreferences.Editor ed = getPrefs().edit();
        ed.remove(KEY_TOKEN_CHIFFRE);
        ed.apply();
    }

    /**
     * Sauvegarde la date de la derniere synchronisation.
     *
     * @param date La date formatee a stocker
     */
    public void sauvegarderDerniereSynchro(String date) {
        SharedPreferences.Editor ed = getPrefs().edit();
        ed.putString(KEY_DERNIERE_SYNCHRO, date);
        ed.apply();
    }

    /**
     * Recupere la date de la derniere synchronisation.
     *
     * @return La date formatee ou null si inexistante
     */
    public String getDerniereSynchro() {
        return getPrefs().getString(KEY_DERNIERE_SYNCHRO, null);
    }

    /**
     * Helper prive pour obtenir l'instance SharedPreferences.
     *
     * @return L'instance SharedPreferences
     */
    private SharedPreferences getPrefs() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}