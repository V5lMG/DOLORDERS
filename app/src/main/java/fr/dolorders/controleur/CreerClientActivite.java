/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * CreerClientActivite.java
 */
package fr.dolorders.controleur;

import static android.widget.Toast.LENGTH_SHORT;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.google.android.material.textfield.TextInputEditText;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.ClientService;

/**
 * Activité de création d’un client.
 * Cette activité permet de saisir les informations d’un client,
 * et délègue la validation et l'enregistrement au service dédié.
 * Un bandeau d’information est utilisé pour afficher les messages
 * globaux (succès/erreur).
 *
 * @author Valentin Munier-Génie
 */
public class CreerClientActivite extends BaseActivite {

    /** Texte affiché dans le bandeau d’information. */
    private TextView texteBandeau;

    /** Conteneur du bandeau d’information (succès/erreur). */
    private ConstraintLayout bandeauInfo;

    /** Champs de saisie. */
    private TextInputEditText champNom;
    private TextInputEditText champAdresse;
    private TextInputEditText champVille;
    private TextInputEditText champCodePostal;
    private TextInputEditText champTelephone;
    private TextInputEditText champMail;

    /** Service métier client. */
    private ClientService clientService;

    /** Instance du client en cours de saisie ou de modification. */
    private Client clientEnCours;

    /**
     * Indicateur du mode de l'activite.
     * Vrai si l'on modifie un client existant, faux pour une creation.
     */
    private boolean modeModification = false;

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
     * Initialise l’activité : entête, vues, services et état initial du bandeau.
     *
     * @param savedInstanceState état sauvegardé
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        initialiserVues();
        initialiserServices();
        configurerGestionClavier();
        masquerBandeau();

        int titreResId = R.string.menu_clients_ajout;

        if (getIntent().hasExtra(getString(R.string.creer_client_extra_client_modifier))) {
            modeModification = true;
            clientEnCours = (Client) getIntent().getSerializableExtra(getString(R.string.creer_client_extra_client_modifier));
            remplirFormulaire(clientEnCours);

            titreResId = R.string.menu_clients_modif;

            Button btnEnregistrer = findViewById(R.id.bouton_sauvegarder_client);
            if (btnEnregistrer != null) {
                btnEnregistrer.setText(R.string.creation_client_bouton_maj);
            }
        }

        configurerEntete(titreResId, R.drawable.ic_croix_ajout, true);
    }

    private void remplirFormulaire(Client client) {
        if (client != null) {
            this.clientEnCours = client;
            champNom.setText(client.getNom());
            champAdresse.setText(client.getAdresse());
            champVille.setText(client.getVille());
            champCodePostal.setText(client.getCodePostal());
            champTelephone.setText(client.getTelephone());
            champMail.setText(client.getMail());
        }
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
     * Configure l'action sur le dernier champ pour fermer le clavier
     * au lieu de donner le focus au bouton.
     */
    private void configurerGestionClavier() {
        champMail.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                enregistrerClient(v);
                return true;
            }
            return false;
        });
    }

    /**
     * Initialise les services utilisés par l’activité.
     */
    private void initialiserServices() {
        clientService = new ClientService(this);
    }

    /**
     * Action de sauvegarde déclenchée par le bouton de validation.
     * Récupère les données, appelle le service et traite l'ensemble des codes retours.
     *
     * @param bouton vue déclenchant l’action (non utilisé)
     */
    public void enregistrerClient(View bouton) {
        masquerClavier(); // Fermeture forcée du clavier
        masquerBandeau();
        effacerErreursChamps();

        Client client = construireClientDepuisFormulaire();
        String[] codesRetour = clientService.traiterEnregistrementClient(client);

        if (codesRetour.length == 0) {
            String message = modeModification ? getString(R.string.creation_client_succes_maj) : getString(R.string.creation_client_succes_creation);
            Toast.makeText(this, message, LENGTH_SHORT).show();

            if (!modeModification) {
                Intent resultIntent = new Intent();
                resultIntent.putExtra(getString(R.string.client_extra_nouveau), client);
                setResult(RESULT_OK, resultIntent);
            }

            finish();
        } else {
            for (String code : codesRetour) {
                traiterErreur(code);
            }
        }
    }

    /**
     * Affiche l'erreur appropriée en fonction du code retourné par le service.
     *
     * @param codeRetour code d'erreur du service
     */
    private void traiterErreur(String codeRetour) {
        String messageGlobal = getString(R.string.erreur_formulaire);

        if (ClientService.RETOUR_CLIENT_EXISTE.equals(codeRetour)) {
            messageGlobal = getString(R.string.erreur_client_deja_existant);
        } else if (ClientService.RETOUR_ERREUR_TECHNIQUE.equals(codeRetour)) {
            messageGlobal = getString(R.string.erreur_sauvegarde);
        } else {
            appliquerErreurChamp(codeRetour);
        }

        afficherErreurGlobal(messageGlobal);
    }

    /**
     * Applique l'erreur sur le champ spécifique concerné.
     *
     * @param codeRetour code d'erreur de validation
     */
    private void appliquerErreurChamp(String codeRetour) {
        if (ClientService.RETOUR_NOM_OBLIGATOIRE.equals(codeRetour)) {
            champNom.setError(getString(R.string.erreur_nom_obligatoire));
        } else if (ClientService.RETOUR_ADRESSE_OBLIGATOIRE.equals(codeRetour)) {
            champAdresse.setError(getString(R.string.erreur_adresse_obligatoire));
        } else if (ClientService.RETOUR_VILLE_OBLIGATOIRE.equals(codeRetour)) {
            champVille.setError(getString(R.string.erreur_ville_obligatoire));
        } else if (ClientService.RETOUR_CP_OBLIGATOIRE.equals(codeRetour)) {
            champCodePostal.setError(getString(R.string.erreur_code_postal_obligatoire));
        } else if (ClientService.RETOUR_CP_FORMAT.equals(codeRetour)) {
            champCodePostal.setError(getString(R.string.erreur_code_postal_5_chiffres));
        } else if (codeRetour.startsWith(ClientService.PREFIXE_TEL)) {
            String codeInterne = codeRetour.replace(ClientService.PREFIXE_TEL, "");
            champTelephone.setError(messageErreurTelephone(codeInterne));
        } else if (codeRetour.startsWith(ClientService.PREFIXE_MAIL)) {
            String codeInterne = codeRetour.replace(ClientService.PREFIXE_MAIL, "");
            champMail.setError(messageErreurMail(codeInterne));
        }
    }

    /**
     * Construit un objet Client à partir des valeurs présentes dans le formulaire.
     *
     * @return client construit depuis les champs
     */
    private Client construireClientDepuisFormulaire() {
        Client client = modeModification ? clientEnCours : new Client();

        client.setNom(lire(champNom));
        client.setAdresse(lire(champAdresse));
        client.setVille(lire(champVille));
        client.setCodePostal(lire(champCodePostal));
        client.setTelephone(lire(champTelephone));
        client.setMail(lire(champMail));

        if (modeModification) {
            client.setMajEnCours(1);
        }

        return client;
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
        String valeur = "";
        if (editText.getText() != null) {
            valeur = editText.getText().toString();
        }
        return valeur;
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
