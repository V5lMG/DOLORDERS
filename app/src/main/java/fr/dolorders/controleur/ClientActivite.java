/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * ClientActivite.java
 */
package fr.dolorders.controleur;

import android.content.Context;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

import fr.dolorders.R;
import fr.dolorders.modele.Client;

/**
 * Activité permettant la saisie et la création d'un nouveau client.
 *
 * Enregistre les clients dans le stockage interne sous forme JSON
 * en utilisant openFileInput/openFileOutput (cours). :contentReference[oaicite:0]{index=0}
 *
 * @author Valentin MUNIER-GENIE
 */
public class ClientActivite extends BaseActivite {

    private static final String NOM_FICHIER_CLIENTS = "clients.json";

    private TextInputEditText champNom;
    private TextInputEditText champAdresse;
    private TextInputEditText champVille;
    private TextInputEditText champCodePostal;
    private TextInputEditText champTelephone;
    private TextInputEditText champMail;

    // Bandeau global (vert/rouge)
    private ConstraintLayout bandeauInfo;
    private TextView texteBandeau;

    @Override
    protected int getLayoutContenu() {
        return R.layout.client_creation;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_clients, R.mipmap.ic_account_circle, true);
        initialiserWidgets();
        masquerBandeau();
    }

    private void initialiserWidgets() {
        champNom = findViewById(R.id.champ_nom_client);
        champAdresse = findViewById(R.id.champ_adresse);
        champVille = findViewById(R.id.champ_ville);
        champCodePostal = findViewById(R.id.champ_code_postal);
        champTelephone = findViewById(R.id.champ_telephone);
        champMail = findViewById(R.id.champ_mail);

        bandeauInfo = findViewById(R.id.bandeau_info);
        texteBandeau = findViewById(R.id.texte_bandeau_info);
    }

    public void enregistrerClient(View bouton) {
        masquerBandeau();

        // Lecture / trim
        String nom = lire(champNom);
        String adresse = lire(champAdresse);
        String ville = lire(champVille);
        String codePostal = lire(champCodePostal);
        String telephone = lire(champTelephone);
        String mail = lire(champMail);

        // Validation (champ par champ)
        boolean toutOk = true;

        if (nom.isEmpty()) {
            champNom.setError(getString(R.string.erreur_nom_obligatoire));
            toutOk = false;
        } else {
            champNom.setError(null);
        }

        if (adresse.isEmpty()) {
            champAdresse.setError(getString(R.string.erreur_adresse_obligatoire));
            toutOk = false;
        } else {
            champAdresse.setError(null);
        }

        if (ville.isEmpty()) {
            champVille.setError(getString(R.string.erreur_ville_obligatoire));
            toutOk = false;
        } else {
            champVille.setError(null);
        }

        if (codePostal.isEmpty()) {
            champCodePostal.setError(getString(R.string.erreur_code_postal_obligatoire));
            toutOk = false;
        } else if (!codePostal.matches("^\\d{5}$")) {
            champCodePostal.setError(getString(R.string.erreur_code_postal_5_chiffres));
            toutOk = false;
        } else {
            champCodePostal.setError(null);
        }

        String erreurTel = verifierTelephone(telephone);
        if (erreurTel != null) {
            champTelephone.setError(erreurTel);
            toutOk = false;
        } else {
            champTelephone.setError(null);
        }

        String erreurMail = verifierEmail(mail);
        if (erreurMail != null) {
            champMail.setError(erreurMail);
            toutOk = false;
        } else {
            champMail.setError(null);
        }

        if (!toutOk) {
            afficherErreurGlobal(getString(R.string.erreur_formulaire));
            return;
        }

        // Création objet métier (on ne vide plus le formulaire)
        Client client = new Client(nom, adresse, ville, codePostal, telephone, mail);

        try {
            JSONArray tableau = lireTableauClients();

            // Vérification d'unicité (par e-mail si présent, sinon par nom + ville)
            if (clientExisteDeja(tableau, client)) {
                afficherErreurGlobal(getString(R.string.erreur_client_deja_existant));
                return;
            }

            tableau.put(client.toJson());
            ecrireTableauClients(tableau);

            // On reste sur la même page, et on garde les valeurs dans les champs
            afficherSuccesGlobal(getString(R.string.client_ajoute_succes, client.getNom()));
        } catch (IOException | JSONException e) {
            afficherErreurGlobal(getString(R.string.erreur_sauvegarde));
        }
    }

    private boolean clientExisteDeja(@NonNull JSONArray tableau, @NonNull Client nouveau) throws JSONException {
        String mailNouveau = nouveau.getMail() == null ? "" : nouveau.getMail().trim().toLowerCase();
        String nomNouveau = nouveau.getNom().trim().toLowerCase();
        String villeNouveau = nouveau.getVille().trim().toLowerCase();

        for (int i = 0; i < tableau.length(); i++) {
            JSONObject o = tableau.getJSONObject(i);

            String mail = o.optString(Client.CLE_MAIL, "").trim().toLowerCase();
            String nom = o.optString(Client.CLE_NOM, "").trim().toLowerCase();
            String ville = o.optString(Client.CLE_VILLE, "").trim().toLowerCase();

            // Priorité au mail si fourni
            if (!mailNouveau.isEmpty() && mailNouveau.equals(mail)) {
                return true;
            }

            // Sinon fallback : même nom + même ville
            if (mailNouveau.isEmpty() && nomNouveau.equals(nom) && villeNouveau.equals(ville)) {
                return true;
            }
        }
        return false;
    }

    private void ecrireTableauClients(@NonNull JSONArray tableau) throws IOException {
        FileOutputStream fichier = openFileOutput(NOM_FICHIER_CLIENTS, Context.MODE_PRIVATE);
        fichier.write(tableau.toString().getBytes());
        fichier.close();
    }

    @NonNull
    private JSONArray lireTableauClients() throws IOException, JSONException {
        String contenu;

        try {
            FileInputStream flux = openFileInput(NOM_FICHIER_CLIENTS);
            BufferedReader br = new BufferedReader(new InputStreamReader(flux));
            StringBuilder sb = new StringBuilder();
            String ligne;
            while ((ligne = br.readLine()) != null) {
                sb.append(ligne);
            }
            flux.close();
            contenu = sb.toString().trim();
        } catch (FileNotFoundException e) {
            return new JSONArray();
        }

        if (contenu.isEmpty()) return new JSONArray();
        return new JSONArray(contenu);
    }

    private void afficherSuccesGlobal(@NonNull String message) {
        bandeauInfo.setBackgroundResource(R.drawable.bg_bandeau_succes);
        texteBandeau.setText(message);
        bandeauInfo.setVisibility(View.VISIBLE);
    }

    private void afficherErreurGlobal(@NonNull String message) {
        bandeauInfo.setBackgroundResource(R.drawable.bg_bandeau_erreur);
        texteBandeau.setText(message);
        bandeauInfo.setVisibility(View.VISIBLE);
    }

    private void masquerBandeau() {
        if (bandeauInfo != null) {
            bandeauInfo.setVisibility(View.GONE);
        }
    }

    @NonNull
    private String lire(TextInputEditText editText) {
        if (editText.getText() == null) return "";
        return editText.getText().toString().trim();
    }

    private String verifierTelephone(@NonNull String telBrut) {
        if (telBrut.trim().isEmpty()) return getString(R.string.erreur_telephone_obligatoire);

        // On accepte espaces / tirets / points
        String tel = telBrut.replace(" ", "").replace("-", "").replace(".", "");

        // +33... -> 0...
        if (tel.startsWith("+33")) tel = "0" + tel.substring(3);

        // Doit contenir uniquement des chiffres
        if (!tel.matches("^\\d+$")) return getString(R.string.erreur_telephone_chiffres_uniquement);

        // Longueur exacte
        if (tel.length() != 10) return getString(R.string.erreur_telephone_10_chiffres);

        // Format FR
        if (!tel.startsWith("0")) return getString(R.string.erreur_telephone_commence_par_0);

        return null; // OK
    }

    private String verifierEmail(@NonNull String mail) {
        if (mail.trim().isEmpty()) return getString(R.string.erreur_mail_obligatoire);

        if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
            if (!mail.contains("@")) return getString(R.string.erreur_mail_sans_arobase);
            if (mail.startsWith("@") || mail.endsWith("@")) return getString(R.string.erreur_mail_arobase_position);
            if (!mail.substring(mail.indexOf("@") + 1).contains(".")) return getString(R.string.erreur_mail_domaine_invalide);
            return getString(R.string.erreur_mail_format);
        }

        return null; // OK
    }
}