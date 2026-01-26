/*
 * Pas de copyright ni de droit d'auteur
 * Article.java
 */
package fr.dolorders.modele.objet;

/**
 * Représente un article (produit) de la commande.
 * @author Xavier Taborda Rodrigo
 */
public class Article {
    private String id;
    private String label;
    private double prix;

    // TODO : Réfléchir sur l'attribution d'un ID.
    // Si utilisation de UUID.randomUUID(), on peut tomber sur le même UUID ??
    public Article(String id,String label, double prix) {
        this.id = id;
        this.label = label;
        this.prix = prix;
    }

    public String getId() { return id; }
    public String getLabel() { return label; }
    public double getPrix() { return prix; }
}

