/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * Utilisateur.java
 */
package fr.dolorders.modele;

import org.json.JSONObject;
import java.io.Serializable;

/**
 * Utilisateur représente l'utilisateur de l'application DolOrders.
 * <p>
 * Cette classe contient les informations nécessaires pour identifier
 * et authentifier un utilisateur, ainsi que pour gérer les données
 * associées à sa session locale.
 * </p>
 *
 * @author TODO
 */
public class Utilisateur implements Serializable {
    private String id;
    private String login;
    private String nom;
    private String prenom;
    private String email;
    private boolean admin;

    // Constructeur vide
    public Utilisateur() {}

    // Constructeur depuis le JSON de l'API Dolibarr
    public Utilisateur(JSONObject json) {
        try {
            this.id = json.optString("id", "0");
            this.login = json.optString("login", "");
            this.nom = json.optString("lastname", "");
            this.prenom = json.optString("firstname", "");
            this.email = json.optString("email", "");
            this.admin = "1".equals(json.optString("admin", "0"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Getters
    public String getNomComplet() {
        return prenom + " " + nom;
    }

    public String getId() { return id; }
    public String getLogin() { return login; }

    public String getPrenom() { return prenom; }
    public String getEmail() { return email; }
    public boolean isAdmin() { return admin; }
}