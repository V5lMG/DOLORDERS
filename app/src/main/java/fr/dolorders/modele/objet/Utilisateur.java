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
     * Nom de famille.
     */
    private String nom;

    /**
     * Prénom.
     */
    private String prenom;

    /**
     * Construit un utilisateur depuis JSON.
     *
     * @param json objet JSON utilisateur
     */
    public Utilisateur(JSONObject json) {
        try {
            this.id     = json.optInt("id", 0);
            this.nom    = json.optString("lastname", "");
            this.prenom = json.optString("firstname", "");
        } catch (Exception e) {
            Log.e("Utilisateur", "Erreur lors du parsing JSON");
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
}