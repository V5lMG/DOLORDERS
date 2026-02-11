/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * LigneCommande.java
 */
package fr.dolorders.modele.objet;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

/**
 * Représente une ligne de la commande (Article + Quantité).
 *
 * @author Xavier Taborda Rodrigo
 */
public class LigneCommande implements Serializable {
    @SerializedName("article")
    private Article article;

    @SerializedName("quantite")
    private int quantite;

    @SerializedName("pourcentage_remise")
    private int pourcentageRemise;

    /** Date et heure de l'ajout/modification de la ligne. */
    @SerializedName("tms_saisie")
    private String tmsSaisie;

    /** Statut de synchronisation avec Dolibarr de la ligne (0 = Non, 1 = Oui). */
    @SerializedName("maj_effectue")
    private int majEffectue;

    public LigneCommande(Article article, int quantite, int pourcentageRemise) {
        this.article = article;
        this.quantite = quantite;
        this.pourcentageRemise = pourcentageRemise;
        this.tmsSaisie = "";
        this.majEffectue = 0;
    }

    public Article getArticle() {
        return article;
    }
    public int getQuantite() {
        return quantite;
    }
    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public int getPourcentageRemise() {
        return pourcentageRemise;
    }

    public void setPourcentageRemise(int pourcentageRemise){
        this.pourcentageRemise = pourcentageRemise;
    }
    public String getTmsSaisie() {
        return tmsSaisie;
    }
    public void setTmsSaisie(String tmsSaisie) {
        this.tmsSaisie = tmsSaisie;
    }

    public int getMajEffectue() {
        return majEffectue;
    }
    public void setMajEffectue(int majEffectue) {
        this.majEffectue = majEffectue;
    }

    /**
     * Récupère le prix unitaire de l'article en format Double.
     * Gère la conversion du format String (Dolibarr) vers Double.
     *
     * @return Le prix unitaire (0.0 si erreur de format).
     */
    public double getPrixUnitaire() {
        if (article == null || article.getPrixHT() == null) {
            return 0.0;
        }
        try {
            String prixClean = article.getPrixHT().replace(",", ".");
            return Double.parseDouble(prixClean);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /**
     * Calcule le prix total de la ligne (Prix Unitaire * Quantité).
     *
     * @return Le montant total de la ligne.
     */
    public double getPrixTotalLigne() {
        double prixUnitaire = getPrixUnitaire();
        double facteurRemise = 1.0 - (pourcentageRemise / 100.0);
        return prixUnitaire * facteurRemise * quantite;
    }
}