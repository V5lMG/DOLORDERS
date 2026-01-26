/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ClientActivite.java
 */
package fr.dolorders.controleur;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONException;

import java.io.IOException;

import fr.dolorders.R;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Activité de création d’un client.
 * Cette activité permet de saisir les informations d’un client,
 * de valider les champs (obligatoiresbet formats), puis
 * d’enregistrer le client dans le stockage local si celui-ci
 * n’existe pas déjà.
 * Un bandeau d’information est utilisé pour afficher les messages
 * globaux (succès/erreur).
 * Les erreurs de saisie sont affichées directement
 * sur les champs via setError().
 *
 * @author Valentin Munier-Génie
 */
public class ClientActivite extends BaseActivite {

    /** Nom du fichier local contenant les clients saisis sur l’appareil. */
    private static final String NOM_FICHIER_CLIENTS = "clients_local.json";

    /** Nom du fichier contenant les clients importés (référence). */
    private static final String NOM_FICHIER_CLIENTS_IMPORTE = "clients_importe.json";

    /** Texte affiché dans le bandeau d’information. */
    private TextView texteBandeau;

    /** Conteneur du bandeau d’information (succès/erreur). */
    private ConstraintLayout bandeauInfo;

    /** Champ de saisie : nom du client. */
    private TextInputEditText champNom;

    /** Champ de saisie : adresse du client. */
    private TextInputEditText champAdresse;

    /** Champ de saisie : ville du client. */
    private TextInputEditText champVille;

    /** Champ de saisie : code postal du client. */
    private TextInputEditText champCodePostal;

    /** Champ de saisie : téléphone du client. */
    private TextInputEditText champTelephone;

    /** Champ de saisie : e-mail du client. */
    private TextInputEditText champMail;

    /** Service de stockage des clients (local + importé). */
    private ClientStockage clientStockage;

    /**
     * Retourne le layout principal de l’écran de création client.
     *
     * @return identifiant du layout
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.client_creation;
    }

    /**
     * Définit la page du manuel d'utilisation associée à cet écran spécifique.
     *
     * @return Le numéro de page (4) correspondant à la documentation de cette fonctionnalité.
     */
    @Override
    protected int getNumeroPageAide() {
        return 4;
    }

    /**
     * Initialise l’activité : entête, vues, services et état initial du bandeau.
     *
     * @param savedInstanceState état sauvegardé
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_clients, R.mipmap.ic_account_circle, true);
        initialiserVues();
        initialiserServices();
        masquerBandeau();
    }

    /**
     * Initialise les vues (champs + bandeau) à partir du layout.
     */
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

    /**
     * Initialise les services utilisés par l’activité.
     */
    private void initialiserServices() {
        clientStockage = new ClientStockage(this, NOM_FICHIER_CLIENTS, NOM_FICHIER_CLIENTS_IMPORTE);
    }

    /**
     * Action de sauvegarde déclenchée par le bouton de validation.
     * Réinitialisation du bandeau et des erreurs
     * Construction du client depuis les champs
     * Validation des champs obligatoires et formats
     * Vérification doublon puis sauvegarde si nécessaire
     *
     * @param bouton vue déclenchant l’action (non utilisé)
     */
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

    /**
     * Construit un objet Client à partir des valeurs présentes dans le formulaire.
     *
     * @return client construit depuis les champs
     */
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

    /**
     * Valide les champs obligatoires et place les erreurs sur les champs concernés.
     * Nom, adresse, ville obligatoires
     * Code postal obligatoire et composé de 5 chiffres
     * @param client client à valider
     * @return true si tous les champs obligatoires sont valides, sinon false
     */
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

    /**
     * Valide les formats du téléphone et de l’e-mail
     * et place les erreurs sur les champs concernés.
     *
     * @param client client à valider
     * @return true si les formats sont valides, sinon false
     */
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

    /**
     * Affiche un bandeau de succès.
     *
     * @param message message à afficher
     */
    private void afficherSuccesGlobal(String message) {
        bandeauInfo.setBackgroundResource(R.drawable.bg_bandeau_succes);
        texteBandeau.setText(message);
        bandeauInfo.setVisibility(View.VISIBLE);
    }

    /**
     * Affiche un bandeau d’erreur.
     *
     * @param message message à afficher
     */
    private void afficherErreurGlobal(String message) {
        bandeauInfo.setBackgroundResource(R.drawable.bg_bandeau_erreur);
        texteBandeau.setText(message);
        bandeauInfo.setVisibility(View.VISIBLE);
    }

    /**
     * Masque le bandeau d’information si celui-ci est initialisé.
     */
    private void masquerBandeau() {
        if (bandeauInfo != null) {
            bandeauInfo.setVisibility(View.GONE);
        }
    }

    /**
     * Supprime toutes les erreurs affichées sur les champs du formulaire.
     */
    private void effacerErreursChamps() {
        champNom.setError(null);
        champAdresse.setError(null);
        champVille.setError(null);
        champCodePostal.setError(null);
        champTelephone.setError(null);
        champMail.setError(null);
    }

    /**
     * Lit le texte d’un champ de saisie.
     *
     * @param editText champ à lire
     * @return texte saisi ou chaîne vide si null
     */
    private String lire(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString();
    }

    /**
     * Convertit un code d’erreur téléphone en message utilisateur.
     *
     * @param code code retourné par Client.validerTelephone()
     * @return message associé
     */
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

    /**
     * Convertit un code d’erreur e-mail en message utilisateur.
     *
     * @param code code retourné par Client.validerEmail()
     * @return message associé
     */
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