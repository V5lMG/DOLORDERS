/*
 * Pas de copyright ni de droit d'auteur      05/02/2026
 * Commande.java
 */

package fr.dolorders.modele.objet;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Objet métier représentant une commande.
 * Elle est sérialisable pour pouvoir être convertie en JSON ou passée entre les Activités.
 *
 * @author Xavier Taborda Rodrigo
 */
public class Commande implements Serializable {

    /** Identifiant unique local de la commande (UUID). */
    @SerializedName("id_local")
    private String idLocal;

    /** Identifiant Dolibarr de la commande (null tant que pas synchronisé). */
    @SerializedName("id_commande_erp")
    private String idCommandeErp;

    /** Identifiant du client (socid). */
    @SerializedName("socid")
    private String idClient;

    /** Nom du client */
    @SerializedName("nom_client")
    private String nomClient;

    /** Date de la commande */
    @SerializedName("date_commande")
    private String dateCommande;

    /** Montant total TTC de la commande. */
    @SerializedName("total_ttc")
    private double totalTTC;

    /** Liste des lignes de commande (Articles). */
    @SerializedName("lines")
    private List<LigneCommande> lignes;

    /** Date de saisie sur la tablette. */
    @SerializedName("tms_saisie")
    private String tmsSaisie;

    /** Date de remontée vers l'ERP. */
    @SerializedName("tms_remontee")
    private String tmsRemontee;

    /** Utilisateur ayant saisi la commande. */
    @SerializedName("fk_user_saisie")
    private String fkUserSaisie;

    /** Statut de synchronisation (0 = Non, 1 = Oui). */
    @SerializedName("maj_effectue")
    private int majEffectue;

    /**
     * Constructeur par défaut
     */
    public Commande() {
        this.idLocal = UUID.randomUUID().toString();
        this.lignes = new ArrayList<>();
        this.majEffectue = 0;
        this.fkUserSaisie = "";
    }

    /**
     * Retourne l'identifiant local de la commande.
     * @return L'ID unique (UUID).
     */
    public String getIdLocal() {
        return idLocal;
    }

    /**
     * Définit l'identifiant local.
     * @param idLocal Nouvel ID.
     */
    public void setIdLocal(String idLocal) {
        this.idLocal = idLocal;
    }

    /**
     * Récupère l'ID de la commande côté serveur (ERP).
     * @return L'ID Dolibarr ou null si pas encore envoyé.
     */
    public String getIdCommandeErp() {
        return idCommandeErp;
    }

    /**
     * Définit l'ID serveur après une synchronisation réussie.
     * @param idCommandeErp ID reçu de Dolibarr.
     */
    public void setIdCommandeErp(String idCommandeErp) {
        this.idCommandeErp = idCommandeErp;
    }

    /**
     * Récupère l'ID du client.
     * @return L'ID Dolibarr.
     */
    public String getIdClient() {
        return idClient;
    }

    /**
     * Associe la commande à un client via son ID.
     * @param idClient ID du client.
     */
    public void setIdClient(String idClient) {
        this.idClient = idClient;
    }

    /**
     * Récupère le nom du client.
     * @return Le nom.
     */
    public String getNomClient() {
        return nomClient;
    }

    /**
     * Définit le nom du client (pour affichage).
     * @param nomClient Nom du client.
     */
    public void setNomClient(String nomClient) {
        this.nomClient = nomClient;
    }

    /**
     * Récupère la date de la commande.
     * @return Date sous forme de texte.
     */
    public String getDateCommande() {
        return dateCommande;
    }

    /**
     * Définit la date de la commande.
     * @param dateCommande Date au format texte.
     */
    public void setDateCommande(String dateCommande) {
        this.dateCommande = dateCommande;
    }

    /**
     * Récupère le montant total TTC.
     * @return Le prix total.
     */
    public double getTotalTTC() {
        return totalTTC;
    }

    /**
     * Définit le montant total de la commande.
     * @param totalTTC Prix total.
     */
    public void setTotalTTC(double totalTTC) {
        this.totalTTC = totalTTC;
    }

    /**
     * Récupère la liste des articles de la commande.
     * @return Liste d'objets LigneCommande.
     */
    public List<LigneCommande> getLignes() {
        return lignes;
    }

    /**
     * Remplace la liste des articles.
     * @param lignes Nouvelle liste d'articles.
     */
    public void setLignes(List<LigneCommande> lignes) {
        this.lignes = lignes;
    }

    /**
     * Récupère la date de saisie sur la tablette.
     * @return Date de saisie.
     */
    public String getTmsSaisie() {
        return tmsSaisie;
    }

    /**
     * Définit la date de saisie.
     * @param tmsSaisie Date de saisie.
     */
    public void setTmsSaisie(String tmsSaisie) {
        this.tmsSaisie = tmsSaisie;
    }

    /**
     * Récupère la date d'envoi vers le serveur.
     * @return Date d'envoi.
     */
    public String getTmsRemontee() {
        return tmsRemontee;
    }

    /**
     * Définit la date d'envoi vers le serveur.
     * @param tmsRemontee Date d'envoi.
     */
    public void setTmsRemontee(String tmsRemontee) {
        this.tmsRemontee = tmsRemontee;
    }

    /**
     * Récupère l'ID de l'utilisateur qui a saisi la commande.
     * @return ID utilisateur.
     */
    public String getFkUserSaisie() {
        return fkUserSaisie;
    }

    /**
     * Définit l'utilisateur qui a saisi la commande.
     * @param fkUserSaisie ID utilisateur.
     */
    public void setFkUserSaisie(String fkUserSaisie) {
        this.fkUserSaisie = fkUserSaisie;
    }

    /**
     * Vérifie si la mise à jour (envoi sur Dolibarr) a été faite.
     * @return 1 si envoyé, 0 sinon.
     */
    public int getMajEffectue() {
        return majEffectue;
    }

    /**
     * Change le statut d'envoi de la commande.
     * @param majEffectue 1 pour envoyé, 0 pour non envoyé.
     */
    public void setMajEffectue(int majEffectue) {
        this.majEffectue = majEffectue;
    }
}
