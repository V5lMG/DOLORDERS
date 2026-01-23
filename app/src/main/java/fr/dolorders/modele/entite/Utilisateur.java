/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * Utilisateur.java
 */
package fr.dolorders.modele.entite;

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

    public Utilisateur(JSONObject json) {
        try {
            this.id     = json.optString("id", "0");
            this.login  = json.optString("login", "");
            this.nom    = json.optString("lastname", "");
            this.prenom = json.optString("firstname", "");
            this.email  = json.optString("email", "");
            this.admin  = "1".equals(json.optString("admin", "0"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    @Override
    public String toString() {
        return "Utilisateur{id=" + id + ", login=" + login + ", nom=" + nom +
                ", prenom=" + prenom + ", email=" + email + ", admin=" + admin + "}";
    }
}