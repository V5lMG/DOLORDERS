/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * Client.java
 */
package fr.dolorders.modele;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public class Client {

    public static final String CLE_ID = "id";
    public static final String CLE_NOM = "nom";
    public static final String CLE_ADRESSE = "adresse";
    public static final String CLE_VILLE = "ville";
    public static final String CLE_CODE_POSTAL = "code_postal";
    public static final String CLE_TELEPHONE = "telephone";
    public static final String CLE_MAIL = "mail";

    private final String id;
    private String nom;
    private String adresse;
    private String ville;
    private String codePostal;
    private String telephone;
    private String mail;

    public Client(@NonNull String nom,
                  @NonNull String adresse,
                  @NonNull String ville,
                  @NonNull String codePostal,
                  @NonNull String telephone,
                  @Nullable String mail) {
        this.id = UUID.randomUUID().toString();
        this.nom = nom;
        this.adresse = adresse;
        this.ville = ville;
        this.codePostal = codePostal;
        this.telephone = telephone;
        this.mail = (mail == null) ? "" : mail;
    }

    @NonNull
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put(CLE_ID, id);
        o.put(CLE_NOM, nom);
        o.put(CLE_ADRESSE, adresse);
        o.put(CLE_VILLE, ville);
        o.put(CLE_CODE_POSTAL, codePostal);
        o.put(CLE_TELEPHONE, telephone);
        o.put(CLE_MAIL, mail);
        return o;
    }

    // Getters
    @NonNull public String getId() { return id; }
    @NonNull public String getNom() { return nom; }
    @NonNull public String getAdresse() { return adresse; }
    @NonNull public String getVille() { return ville; }
    @NonNull public String getCodePostal() { return codePostal; }
    @NonNull public String getTelephone() { return telephone; }
    @NonNull public String getMail() { return mail; }
}
