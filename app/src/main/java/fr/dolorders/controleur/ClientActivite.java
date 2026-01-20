package fr.dolorders.controleur;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONException;

import java.io.IOException;

import fr.dolorders.R;
import fr.dolorders.modele.ClientStockage;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.utilitaire.DateUtilitaire;

public class ClientActivite extends BaseActivite {

    private static final String NOM_FICHIER_CLIENTS = "clients_local.json";
    private static final String NOM_FICHIER_CLIENTS_IMPORTE = "clients_importe.json";

    private TextView texteBandeau;
    private ConstraintLayout bandeauInfo;

    private TextInputEditText champNom;
    private TextInputEditText champAdresse;
    private TextInputEditText champVille;
    private TextInputEditText champCodePostal;
    private TextInputEditText champTelephone;
    private TextInputEditText champMail;

    private ClientStockage clientStockage;

    @Override
    protected int getLayoutContenu() {
        return R.layout.client_creation;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_clients, R.mipmap.ic_account_circle, true);
        initialiserVues();
        initialiserServices();
        masquerBandeau();
    }

    private void initialiserVues() {
        champNom = findViewById(R.id.champ_nom_client);
        champAdresse = findViewById(R.id.champ_adresse);
        champVille = findViewById(R.id.champ_ville);
        champCodePostal = findViewById(R.id.champ_code_postal);
        champTelephone = findViewById(R.id.champ_telephone);
        champMail = findViewById(R.id.champ_mail);

        bandeauInfo = findViewById(R.id.bandeau_info);
        texteBandeau = findViewById(R.id.texte_bandeau_info);
    }

    private void initialiserServices() {
        clientStockage = new ClientStockage(this, NOM_FICHIER_CLIENTS, NOM_FICHIER_CLIENTS_IMPORTE);
    }

    public void enregistrerClient(View bouton) {
        masquerBandeau();
        effacerErreursChamps();

        Client client = construireClientDepuisFormulaire();

        boolean formulaireValide = validerChampsObligatoires(client);
        formulaireValide = validerFormats(client) && formulaireValide;

        if (!formulaireValide) {
            afficherErreurGlobal(getString(R.string.erreur_formulaire));
            return;
        }

        try {
            boolean existe = clientStockage.clientExisteDeja(client);

            if (existe) {
                afficherErreurGlobal(getString(R.string.erreur_client_deja_existant));
            } else {
                clientStockage.ajouterDansLocal(client);
                afficherSuccesGlobal(getString(R.string.client_ajoute_succes, client.getNom()));
            }
        } catch (IOException | JSONException e) {
            afficherErreurGlobal(getString(R.string.erreur_sauvegarde));
        }
    }

    private Client construireClientDepuisFormulaire() {
        Client client = new Client();

        client.setNom(lire(champNom));
        client.setAdresse(lire(champAdresse));
        client.setVille(lire(champVille));
        client.setCodePostal(lire(champCodePostal));
        client.setTelephone(lire(champTelephone));
        client.setMail(lire(champMail));

        client.setTmsSaisie(DateUtilitaire.getMaintenantDate());
        client.setTmsRemontee(DateUtilitaire.getDateTemporaire());
        client.setMajEffectue(0);
        client.setFkUserSaisie("TOTO"); // STUB TODO revoir le nom de l'utilisateur connecté

        return client;
    }

    private boolean validerChampsObligatoires(Client client) {
        boolean ok = true;

        if (client.getNom().isEmpty()) {
            champNom.setError(getString(R.string.erreur_nom_obligatoire));
            ok = false;
        }

        if (client.getAdresse().isEmpty()) {
            champAdresse.setError(getString(R.string.erreur_adresse_obligatoire));
            ok = false;
        }

        if (client.getVille().isEmpty()) {
            champVille.setError(getString(R.string.erreur_ville_obligatoire));
            ok = false;
        }

        if (client.getCodePostal().isEmpty()) {
            champCodePostal.setError(getString(R.string.erreur_code_postal_obligatoire));
            ok = false;
        } else if (!client.getCodePostal().matches("^\\d{5}$")) {
            champCodePostal.setError(getString(R.string.erreur_code_postal_5_chiffres));
            ok = false;
        }

        return ok;
    }

    private boolean validerFormats(Client client) {
        boolean ok = true;

        String codeTel = client.validerTelephone();
        if (codeTel != null) {
            champTelephone.setError(messageErreurTelephone(codeTel));
            ok = false;
        }

        String codeMail = client.validerEmail();
        if (codeMail != null) {
            champMail.setError(messageErreurMail(codeMail));
            ok = false;
        }

        return ok;
    }

    private void afficherSuccesGlobal(String message) {
        bandeauInfo.setBackgroundResource(R.drawable.bg_bandeau_succes);
        texteBandeau.setText(message);
        bandeauInfo.setVisibility(View.VISIBLE);
    }

    private void afficherErreurGlobal(String message) {
        bandeauInfo.setBackgroundResource(R.drawable.bg_bandeau_erreur);
        texteBandeau.setText(message);
        bandeauInfo.setVisibility(View.VISIBLE);
    }

    private void masquerBandeau() {
        if (bandeauInfo != null) {
            bandeauInfo.setVisibility(View.GONE);
        }
    }

    private void effacerErreursChamps() {
        champNom.setError(null);
        champAdresse.setError(null);
        champVille.setError(null);
        champCodePostal.setError(null);
        champTelephone.setError(null);
        champMail.setError(null);
    }

    private String lire(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString();
    }

    private String messageErreurTelephone(String code) {
        String message = getString(R.string.erreur_telephone_invalide);

        if (Client.CODE_TEL_OBLIGATOIRE.equals(code)) {
            message = getString(R.string.erreur_telephone_obligatoire);
        } else if (Client.CODE_TEL_10_CHIFFRES.equals(code)) {
            message = getString(R.string.erreur_telephone_10_chiffres);
        } else if (Client.CODE_TEL_COMMENCE_0.equals(code)) {
            message = getString(R.string.erreur_telephone_commence_par_0);
        }

        return message;
    }

    private String messageErreurMail(String code) {
        String message = getString(R.string.erreur_mail_invalide);

        if (Client.CODE_MAIL_OBLIGATOIRE.equals(code)) {
            message = getString(R.string.erreur_mail_obligatoire);
        } else if (Client.CODE_MAIL_SANS_AROBASE.equals(code)) {
            message = getString(R.string.erreur_mail_sans_arobase);
        } else if (Client.CODE_MAIL_AROBASE_POSITION.equals(code)) {
            message = getString(R.string.erreur_mail_arobase_position);
        } else if (Client.CODE_MAIL_DOMAINE_INVALIDE.equals(code)) {
            message = getString(R.string.erreur_mail_domaine_invalide);
        } else if (Client.CODE_MAIL_FORMAT.equals(code)) {
            message = getString(R.string.erreur_mail_format);
        }

        return message;
    }
}
