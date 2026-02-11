/*
 * Pas de copyright ni de droit d'auteur      09/02/2026
 * FiltreRechercheClient.java
 */
package fr.dolorders.modele.objet;

/**
 * Objet regroupant les critères de recherche pour les clients lors de la création d'une commande.
 *
 * @author Xavier Taborda Rodrigo
 */
public class FiltreRechercheClient {
    private final String id;
    private final String nom;
    private final String adresse;
    private final String codePostal;
    private final String ville;
    private final String telephone;

    public FiltreRechercheClient(String id, String nom, String adresse, String codePostal, String ville, String telephone) {
        this.id = id;
        this.nom = nom;
        this.adresse = adresse;
        this.codePostal = codePostal;
        this.ville = ville;
        this.telephone = telephone;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getAdresse() { return adresse; }
    public String getCodePostal() { return codePostal; }
    public String getVille() { return ville; }
    public String getTelephone() { return telephone; }
}