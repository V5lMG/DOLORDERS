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

    /** L'objet article associé à cette ligne */
    @SerializedName("article")
    private Article article;

    /** Nombre d'articles commandés */
    @SerializedName("quantite")
    private int quantite;

    /** Pourcentage de remise appliqué sur le prix unitaire */
    @SerializedName("pourcentage_remise")
    private int pourcentageRemise;

    /** Date et heure de l'ajout/modification de la ligne. */
    @SerializedName("tms_saisie")
    private String tmsSaisie;

    /** Statut de synchronisation avec Dolibarr de la ligne (0 = Non, 1 = Oui). */
    @SerializedName("maj_effectue")
    private int majEffectue;

    /**
     * Constructeur pour initialiser une nouvelle ligne de commande.
     * @param article L'article commandé.
     * @param quantite Le nombre d'articles.
     * @param pourcentageRemise Le taux de remise.
     */
    public LigneCommande(Article article, int quantite, int pourcentageRemise) {
        this.article = article;
        this.quantite = quantite;
        this.pourcentageRemise = pourcentageRemise;
        this.tmsSaisie = "";
        this.majEffectue = 0;
    }

    /** Retourne l'article. */
    public Article getArticle() {
        return article;
    }

    /** Retourne la quantité. */
    public int getQuantite() {
        return quantite;
    }

    /** Définit la quantité. */
    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    /** Retourne le pourcentage de remise. */
    public int getPourcentageRemise() {
        return pourcentageRemise;
    }

    /** Définit le pourcentage de remise. */
    public void setPourcentageRemise(int pourcentageRemise){
        this.pourcentageRemise = pourcentageRemise;
    }

    /** Retourne la date de saisie. */
    public String getTmsSaisie() {
        return tmsSaisie;
    }

    /** Définit la date de saisie. */
    public void setTmsSaisie(String tmsSaisie) {
        this.tmsSaisie = tmsSaisie;
    }

    /** Retourne le statut de synchronisation. */
    public int getMajEffectue() {
        return majEffectue;
    }

    /** Définit le statut de synchronisation. */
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
        double prix = 0.0;
        if (article != null && article.getPrixHT() != null) {
            try {
                String prixClean = article.getPrixHT().replace(",", ".");
                prix = Double.parseDouble(prixClean);
            } catch (NumberFormatException e) {
                prix = 0.0;
            }
        }
        return prix;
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
