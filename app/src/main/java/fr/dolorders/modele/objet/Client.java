/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * Client.java
 */
package fr.dolorders.modele.objet;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.UUID;

/**
 * Modèle représentant un client de l’application.
 * Cette classe contient les informations saisies
 * pour un client (identité, coordonnées, métadonnées)
 * et propose des méthodes de validation simples pour
 * le téléphone et l’e-mail.
 *
 * @author Valentin Munier-Génie
 */
public class Client implements Serializable {

    /** Code de validation : téléphone obligatoire. */
    public static final String CODE_TEL_OBLIGATOIRE = "TEL_OBLIGATOIRE";

    /** Code de validation : téléphone doit contenir 10 chiffres. */
    public static final String CODE_TEL_10_CHIFFRES = "TEL_10_CHIFFRES";

    /** Code de validation : téléphone doit commencer par 0. */
    public static final String CODE_TEL_COMMENCE_0 = "TEL_COMMENCE_0";

    /** Code de validation : e-mail obligatoire. */
    public static final String CODE_MAIL_OBLIGATOIRE = "MAIL_OBLIGATOIRE";

    /** Code de validation : e-mail doit contenir une arobase (@). */
    public static final String CODE_MAIL_SANS_AROBASE = "MAIL_SANS_AROBASE";

    /** Code de validation : arobase mal placée (au début ou à la fin). */
    public static final String CODE_MAIL_AROBASE_POSITION = "MAIL_AROBASE_POSITION";

    /** Code de validation : domaine invalide (absence de point). */
    public static final String CODE_MAIL_DOMAINE_INVALIDE = "MAIL_DOMAINE_INVALIDE";

    /** Code de validation : format d’e-mail invalide (ex : présence d’espaces). */
    public static final String CODE_MAIL_FORMAT = "MAIL_FORMAT";

    /** Identifiant unique du client (généré à la création). */
    @SerializedName("id")
    private String id;

    /** Nom du client. */
    @SerializedName("nom_client")
    private String nom;

    /** Adresse postale du client. */
    @SerializedName("adresse")
    private String adresse;

    /** Ville du client. */
    @SerializedName("ville")
    private String ville;

    /** Code postal du client. */
    @SerializedName("code_postal")
    private String codePostal;

    /** Numéro de téléphone du client. */
    @SerializedName("telephone")
    private String telephone;

    /** Adresse e-mail du client. */
    @SerializedName("email")
    private String mail;

    /** Horodatage de saisie (format texte). */
    @SerializedName("tms_saisie")
    private String tmsSaisie;

    /** Horodatage de remontée (format texte). */
    @SerializedName("tms_remontee")
    private String tmsRemontee;

    /** Horodatage de modification (format texte). */
    @SerializedName("tms_modifiee")
    private String tmsModifiee;


    /** Indicateur de mise à jour effectuée. */
    @SerializedName("maj_effectue")
    private int majEffectue;

    /** Indicateur de mise à jour en cours. */
    @SerializedName("maj_en_cours")
    private int majEnCours;


    /** Identifiant de l’utilisateur ayant saisi le client. */
    @SerializedName("fk_user_saisie")
    private int fkUserSaisie;

    /** Nom et prénom de l’utilisateur ayant saisi le client. */
    @SerializedName("commercial_name")
    private String commercialName;

    /**
     * Construit un client avec un identifiant unique et des champs initialisés.
     */
    public Client() {
        this.id = UUID.randomUUID().toString();
        this.nom = "";
        this.adresse = "";
        this.ville = "";
        this.codePostal = "";
        this.telephone = "";
        this.mail = "";
        this.tmsSaisie = "";
        this.tmsRemontee = "";
        this.tmsModifiee = "";
        this.majEnCours = 0;
        this.majEffectue = 0;
        this.fkUserSaisie = 0;
        this.commercialName = "";
    }

    /**
     * Définit l'id' du client.
     *
     * @param id id du client
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Définit le nom du client.
     *
     * @param nom nom du client
     */
    public void setNom(String nom) {
        this.nom = nom;
    }

    /**
     * Définit l’adresse du client.
     *
     * @param adresse adresse postale
     */
    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    /**
     * Définit la ville du client.
     *
     * @param ville ville du client
     */
    public void setVille(String ville) {
        this.ville = ville;
    }

    /**
     * Définit le code postal du client.
     *
     * @param codePostal code postal
     */
    public void setCodePostal(String codePostal) {
        this.codePostal = codePostal;
    }

    /**
     * Définit le téléphone du client.
     *
     * @param telephone numéro de téléphone
     */
    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    /**
     * Définit l’e-mail du client.
     *
     * @param mail adresse e-mail
     */
    public void setMail(String mail) {
        this.mail = mail;
    }

    /**
     * Définit l’horodatage de saisie.
     *
     * @param tmsSaisie horodatage de saisie
     */
    public void setTmsSaisie(String tmsSaisie) {
        this.tmsSaisie = tmsSaisie;
    }

    /**
     * Définit l’horodatage de remontée.
     *
     * @param tmsRemontee horodatage de remontée
     */
    public void setTmsRemontee(String tmsRemontee) {
        this.tmsRemontee = tmsRemontee;
    }

    /**
     * Définit l’horodatage de modification.
     *
     * @param tmsModifiee horodatage de modification
     */
    public void setTmsModifiee(String tmsModifiee) {
        this.tmsModifiee = tmsModifiee;
    }

    /**
     * Définit l’indicateur de mise à jour.
     *
     * @param majEnCours valeur de mise à jour
     */
    public void setMajEnCours(int majEnCours) {
        this.majEnCours = majEnCours;
    }

    /**
     * Définit l’indicateur de mise à jour.
     *
     * @param majEffectue valeur de mise à jour
     */
    public void setMajEffectue(int majEffectue) {
        this.majEffectue = majEffectue;
    }

    /**
     * Définit l’utilisateur ayant saisi le client.
     *
     * @param fkUserSaisie identifiant utilisateur
     */
    public void setFkUserSaisie(int fkUserSaisie) {
        this.fkUserSaisie = fkUserSaisie;
    }

    /**
     * Définit le nom et le prénom
     * de l'utilisateur ayant saisi le client.
     *
     * @param commercialName nom et prénom de utilisateur
     */
    public void setCommercialName(String commercialName) {
        this.commercialName = commercialName;
    }

    /**
     * Retourne l’identifiant unique du client.
     *
     * @return id du client
     */
    public String getId() {
        return id;
    }

    /**
     * Retourne le nom du client.
     *
     * @return nom
     */
    public String getNom() {
        return nom;
    }

    /**
     * Retourne l’adresse du client.
     *
     * @return adresse
     */
    public String getAdresse() {
        return adresse;
    }

    /**
     * Retourne la ville du client.
     *
     * @return ville
     */
    public String getVille() {
        return ville;
    }

    /**
     * Retourne le code postal du client.
     *
     * @return code postal
     */
    public String getCodePostal() {
        return codePostal;
    }

    /**
     * Retourne le téléphone du client.
     *
     * @return téléphone
     */
    public String getTelephone() {
        return telephone;
    }

    /**
     * Retourne l’e-mail du client.
     *
     * @return e-mail
     */
    public String getMail() {
        return mail;
    }

    /**
     * Retourne l’horodatage de saisie.
     *
     * @return horodatage de saisie
     */
    public String getTmsSaisie() {
        return tmsSaisie;
    }

    /**
     * Retourne l’horodatage de modification.
     *
     * @return horodatage de modification
     */
    public String getTmsModifiee() {
        return tmsModifiee;
    }

    /**
     * Retourne l’indicateur de mise à jour en cours.
     *
     * @return indicateur maj
     */
    public int getMajEnCours() {
        return majEnCours;
    }

    /**
     * Retourne l’identifiant de l’utilisateur ayant saisi le client.
     *
     * @return identifiant utilisateur
     */
    public int getFkUserSaisie() {
        return fkUserSaisie;
    }

    /**
     * Retourne le nom et prénom de l’utilisateur ayant saisi le client.
     *
     * @return nom et prénom de l'utilisateur
     */
    public String getCommercialName() {
        return commercialName;
    }

    /**
     * Valide le numéro de téléphone.
     * Obligatoire
     * Longueur exacte : 10 caractères
     * Doit commencer par "0"
     *
     * @return un code d’erreur ou null si valide
     */
    public String validerTelephone() {
        if (telephone == null || telephone.isEmpty()) {
            return CODE_TEL_OBLIGATOIRE;
        }

        if (telephone.length() != 10) {
            return CODE_TEL_10_CHIFFRES;
        }

        if (!telephone.startsWith("0")) {
            return CODE_TEL_COMMENCE_0;
        }

        return null;
    }

    /**
     * Valide l’adresse e-mail.
     * Obligatoire
     * Doit contenir une arobase (@)
     * L’arobase ne peut pas être en début ou en fin
     * Le domaine (après @) doit contenir un point
     * Ne doit pas contenir d’espace
     *
     * @return un code d’erreur ou null si valide
     */
    public String validerEmail() {
        if (mail == null || mail.isEmpty()) {
            return CODE_MAIL_OBLIGATOIRE;
        }

        if (!mail.contains("@")) {
            return CODE_MAIL_SANS_AROBASE;
        }

        if (mail.startsWith("@") || mail.endsWith("@")) {
            return CODE_MAIL_AROBASE_POSITION;
        }

        int indexArobase = mail.indexOf("@");
        String domaine = mail.substring(indexArobase + 1);

        if (!domaine.contains(".")) {
            return CODE_MAIL_DOMAINE_INVALIDE;
        }

        if (mail.contains(" ")) {
            return CODE_MAIL_FORMAT;
        }

        return null;
    }

    /**
     * Retourne la representation textuelle du client.
     * Cette methode est utilisee par l'adaptateur pour le filtrage de la liste.
     *
     * @return Le nom du client utilise comme reference pour l'affichage et la recherche.
     */
    @Override
    public String toString() {
        return nom;
    }
}