/*
 * Pas de copyright ni de droit d'auteur      09/02/2026
 * FiltreRechercheClient.java
 */
package fr.dolorders.modele.objet;

/**
 * Objet regroupant les critères de recherche d'un client lors de la création d'une commande.
 *
 * @author Xavier Taborda Rodrigo
 */
public class FiltreRechercheClient {

    /** Identifiant (ID) du client recherché */
    private final String id;

    /** Nom du client recherché */
    private final String nom;

    /** Adresse postale du client recherché */
    private final String adresse;

    /** Code postal du client recherché */
    private final String codePostal;

    /** Ville du client recherché */
    private final String ville;

    /** Numéro de téléphone du client recherché */
    private final String telephone;

    /**
     * Constructeur initialisant tous les critères de recherche.
     * @param id Identifiant.
     * @param nom Nom complet ou partiel.
     * @param adresse Adresse.
     * @param codePostal Code postal.
     * @param ville Ville.
     * @param telephone Téléphone.
     */
    public FiltreRechercheClient(String id, String nom, String adresse,
                                 String codePostal, String ville, String telephone) {
        this.id = id;
        this.nom = nom;
        this.adresse = adresse;
        this.codePostal = codePostal;
        this.ville = ville;
        this.telephone = telephone;
    }

    /**
     * @return L'identifiant du filtre.
     */
    public String getId() {
        return id;
    }

    /**
     * @return Le nom du filtre.
     */
    public String getNom() {
        return nom;
    }

    /**
     * @return L'adresse du filtre.
     */
    public String getAdresse() {
        return adresse;
    }

    /**
     * @return Le code postal du filtre.
     */
    public String getCodePostal() {
        return codePostal;
    }

    /**
     * @return La ville du filtre.
     */
    public String getVille() {
        return ville;
    }

    /**
     * @return Le téléphone du filtre.
     */
    public String getTelephone() {
        return telephone;
    }
}
