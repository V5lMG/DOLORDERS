/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * Client.java
 */
package fr.dolorders.modele.objet;

import com.google.gson.annotations.SerializedName;

import java.util.UUID;

public class Client {

    public static final String CODE_TEL_OBLIGATOIRE = "TEL_OBLIGATOIRE";
    public static final String CODE_TEL_10_CHIFFRES = "TEL_10_CHIFFRES";
    public static final String CODE_TEL_COMMENCE_0 = "TEL_COMMENCE_0";

    public static final String CODE_MAIL_OBLIGATOIRE = "MAIL_OBLIGATOIRE";
    public static final String CODE_MAIL_SANS_AROBASE = "MAIL_SANS_AROBASE";
    public static final String CODE_MAIL_AROBASE_POSITION = "MAIL_AROBASE_POSITION";
    public static final String CODE_MAIL_DOMAINE_INVALIDE = "MAIL_DOMAINE_INVALIDE";
    public static final String CODE_MAIL_FORMAT = "MAIL_FORMAT";

    @SerializedName("id")
    private final String id;

    @SerializedName("nom_client")
    private String nom;

    @SerializedName("adresse")
    private String adresse;

    @SerializedName("ville")
    private String ville;

    @SerializedName("code_postal")
    private String codePostal;

    @SerializedName("telephone")
    private String telephone;

    @SerializedName("email")
    private String mail;

    @SerializedName("tms_saisie")
    private String tmsSaisie;

    @SerializedName("tms_remontee")
    private String tmsRemontee;

    @SerializedName("maj_effectue")
    private int majEffectue;

    @SerializedName("fk_user_saisie")
    private String fkUserSaisie;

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
        this.majEffectue = 0;
        this.fkUserSaisie = "";
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public void setCodePostal(String codePostal) {
        this.codePostal = codePostal;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public void setMail(String mail) {
        this.mail = mail;
    }

    public void setTmsSaisie(String tmsSaisie) {
        this.tmsSaisie = tmsSaisie;
    }

    public void setTmsRemontee(String tmsRemontee) {
        this.tmsRemontee = tmsRemontee;
    }

    public void setMajEffectue(int majEffectue) {
        this.majEffectue = majEffectue;
    }

    public void setFkUserSaisie(String fkUserSaisie) {
        this.fkUserSaisie = fkUserSaisie;
    }


    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getAdresse() {
        return adresse;
    }

    public String getVille() {
        return ville;
    }

    public String getCodePostal() {
        return codePostal;
    }

    public String getTelephone() {
        return telephone;
    }

    public String getMail() {
        return mail;
    }

    public String getTmsSaisie() {
        return tmsSaisie;
    }

    public String getTmsRemontee() {
        return tmsRemontee;
    }

    public int getMajEffectue() {
        return majEffectue;
    }

    public String getFkUserSaisie() {
        return fkUserSaisie;
    }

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
}
