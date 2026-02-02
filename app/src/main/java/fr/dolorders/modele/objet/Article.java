/*
 * Pas de copyright ni de droit d'auteur
 * Article.java
 */
package fr.dolorders.modele.objet;

import java.io.Serializable;

/**
 * Représente un article (produit) de la commande.
 * @author Xavier Taborda Rodrigo
 */
public class Article implements Serializable {
    private String id;
    private String label;
    private double prix;

    public Article(String id,String label, double prix) {
        this.id = id;
        this.label = label;
        this.prix = prix;
    }

    public String getId() { return id; }
    public String getLabel() { return label; }
    public double getPrix() { return prix; }
}

