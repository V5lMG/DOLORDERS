/*
 * Pas de copyright ni de droit d'auteur      20/01/2026
 * Utilisateur.java
 */
package fr.dolorders.modele.objet;

import android.util.Log;

import org.json.JSONObject;
import java.io.Serializable;

/**
 * Représente un utilisateur DolOrders.
 * Contient les données d'identité issues
 * de l'API Dolibarr et utilisées localement.
 * Objet transférable entre activités.
 *
 * @author Erwan Thierry
 * @author Valentin Munier-Génie
 */
public class Utilisateur implements Serializable {

    /**
     * Identifiant unique utilisateur.
     */
    private int id;

    /**
     * Login de connexion.
     */
    private String login;

    /**
     * Nom de famille.
     */
    private String nom;

    /**
     * Prénom.
     */
    private String prenom;

    /**
     * Adresse email.
     */
    private String email;

    /**
     * Indique un compte administrateur.
     */
    private boolean admin;

    /**
     * Constructeur vide requis.
     */
    public Utilisateur() {}

    /**
     * Construit un utilisateur depuis JSON.
     *
     * @param json objet JSON utilisateur
     */
    public Utilisateur(JSONObject json) {
        try {
            this.id     = json.optInt("id", 0);
            this.login  = json.optString("login", "");
            this.nom    = json.optString("lastname", "");
            this.prenom = json.optString("firstname", "");
            this.email  = json.optString("email", "");
            this.admin  = "1".equals(json.optString("admin", "0"));
        } catch (Exception e) {
            Log.e("Utilisateur", "Erreur lors du parsing JSON", e);
        }
    }

    /**
     * Retourne l'identifiant utilisateur.
     *
     * @return id utilisateur
     */
    public int getId() {
        return id;
    }

    /**
     * Retourne le nom de famille.
     *
     * @return nom utilisateur
     */
    public String getNom() {
        return nom;
    }

    /**
     * Retourne le prénom.
     *
     * @return prénom utilisateur
     */
    public String getPrenom() {
        return prenom;
    }

    /**
     * Retourne le login de connexion.
     * @return login
     */
    public String getLogin() {
        return login;
    }

    /**
     * Retourne l'adresse email.
     * @return email
     */
    public String getEmail() {
        return email;
    }

    /**
     * Indique si l'utilisateur possède les droits administrateur.
     * @return true si admin
     */
    public boolean isAdmin() {
        return admin;
    }
}