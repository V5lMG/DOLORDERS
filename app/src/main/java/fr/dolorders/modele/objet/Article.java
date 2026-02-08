/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * Article.java
 */
package fr.dolorders.modele.objet;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

/**
 * Modèle représentant un article (produit ou service).
 * <p>
 * Structure minimaliste basée sur String pour garantir la robustesse
 * du parsing (Gson) et la compatibilité avec l'objet Client.
 * </p>
 *
 * @author Erwan Thierry
 */
public class Article implements Serializable {

    /** Identifiant unique de l'article (rowid Dolibarr). */
    @SerializedName("id")
    private String id;

    /** Référence de l'article (ex: REF-001). */
    @SerializedName("ref")
    private String ref;

    /** Libellé / Nom de l'article. */
    @SerializedName("label")
    private String label;

    /** Prix unitaire Hors Taxe. */
    @SerializedName("price")
    private String prixHT;

    /** Taux de TVA (nécessaire pour la future commande). */
    @SerializedName("tva_tx")
    private String tvaTx;

    /**
     * Constructeur par défaut.
     * Initialise les champs à vide pour éviter les NullPointerException.
     */
    public Article() {
        this.id = "";
        this.ref = "";
        this.label = "";
        this.prixHT = "0";
        this.tvaTx = "0";
    }

    /**
     * Définit l'identifiant unique.
     * @param id rowid
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Définit la référence.
     * @param ref référence
     */
    public void setRef(String ref) {
        this.ref = ref;
    }

    /**
     * Définit le libellé.
     * @param label nom de l'article
     */
    public void setLabel(String label) {
        this.label = label;
    }

    /**
     * Définit le prix HT.
     * @param prixHT prix en String
     */
    public void setPrixHT(String prixHT) {
        this.prixHT = prixHT;
    }

    /**
     * Définit le taux de TVA.
     * @param tvaTx taux en String
     */
    public void setTvaTx(String tvaTx) {
        this.tvaTx = tvaTx;
    }

    /**
     * Retourne l'identifiant unique.
     * @return id
     */
    public String getId() {
        return id;
    }

    /**
     * Retourne la référence.
     * @return ref
     */
    public String getRef() {
        return ref;
    }

    /**
     * Retourne le libellé.
     * @return label
     */
    public String getLabel() {
        return label;
    }

    /**
     * Retourne le prix HT.
     * @return prix HT (String)
     */
    public String getPrixHT() {
        return prixHT;
    }

    /**
     * Retourne le taux de TVA.
     * @return tva (String)
     */
    public String getTvaTx() {
        return tvaTx;
    }
}