/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * LigneCommande.java
 */
package fr.dolorders.modele.objet;

import java.io.Serializable;

/**
 * Représente une ligne de la commande (Article + Quantité).
 *
 * @author Xavier Taborda Rodrigo
 */
public class LigneCommande implements Serializable {
    private Article article;
    private int quantite;

    public LigneCommande(Article article, int quantite) {
        this.article = article;
        this.quantite = quantite;
    }

    public Article getArticle() { return article; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }

    // Calcul automatique du prix total de la ligne
    public double getPrixTotalLigne() {
        return article.getPrix() * quantite;
    }
}