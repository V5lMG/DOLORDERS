/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * ConnexionActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.webkit.URLUtil;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.modele.service.AuthentificationService;
import fr.dolorders.modele.service.ApiService;
import fr.dolorders.modele.stockage.SessionStockage;
import fr.dolorders.utilitaire.AideUtilitaire;

/**
 * Écran de connexion à l'API.
 * Valide les champs, déclenche l'auth,
 * gère l'historique d'URL et redirige.
 *
 * @author Erwan Thierry
 */
public class ConnexionActivite extends AppCompatActivity {

    /**
     * Champ identifiant utilisateur.
     */
    private EditText inputIdentifiant;

    /**
     * Champ mot de passe.
     */
    private EditText inputMotDePasse;

    /**
     * Champ URL API avec autocomplétion.
     */
    private AutoCompleteTextView autoCompleteUrlApi;

    /**
     * Bandeau d'erreur visible/masqué.
     */
    private TextView bandeauErreur;

    /**
     * Stockage local de la session.
     */
    private SessionStockage sessionStockage;

    /**
     * Service d'authentification réseau.
     */
    private AuthentificationService authentificationService;

    /**
     * Initialise l'UI et les services.
     *
     * @param savedInstanceState état sauvegardé
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.portail_connexion);

        initialiserVues();
        initialiserModele();
        configurerInterface();
        chargerHistoriqueUrls();
        redirigerSiSessionExiste();
    }

    /**
     * Bind les vues de l'écran.
     */
    private void initialiserVues() {
        inputIdentifiant = findViewById(R.id.inputIdentifiant);
        inputMotDePasse = findViewById(R.id.inputPassword);
        autoCompleteUrlApi = findViewById(R.id.autoCompleteApiUrl);
        bandeauErreur = findViewById(R.id.txtErreurConnexion);
    }

    /**
     * Initialise le stockage et les services.
     */
    private void initialiserModele() {
        sessionStockage = new SessionStockage(this);
        authentificationService = new AuthentificationService(this, sessionStockage);
    }

    /**
     * Configure l'autocomplétion d'URL.
     */
    private void configurerInterface() {
        autoCompleteUrlApi.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                autoCompleteUrlApi.showDropDown();
            }
        });
    }

    /**
     * Charge l'historique d'URL dans l'UI.
     */
    private void chargerHistoriqueUrls() {
        List<String> urls = sessionStockage.lireHistoriqueUrlsListe();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                urls
        );

        autoCompleteUrlApi.setAdapter(adapter);
    }

    /**
     * Redirige si un token existe déjà.
     */
    private void redirigerSiSessionExiste() {
        boolean sessionExiste = sessionExisteDeja();

        if (sessionExiste) {
            lancerAccueil(null);
        }
    }

    /**
     * Vérifie la présence du token local.
     *
     * @return true si session existante
     */
    private boolean sessionExisteDeja() {
        String token = sessionStockage.recupererTokenSecurise();

        boolean existe = false;

        if (token != null) {
            if (!token.isEmpty()) {
                existe = true;
            }
        }

        return existe;
    }

    /**
     * Lance la connexion via le bouton.
     *
     * @param v vue à l'origine du clic
     */
    public void onClickConnexionUtilisateur(View v) {
        masquerErreur();

        String login = lireChamp(inputIdentifiant);
        String mdp = lireChamp(inputMotDePasse);
        String baseUrl = lireChamp(autoCompleteUrlApi);

        boolean champsOk = verifierChamps(login, mdp, baseUrl);

        if (!champsOk) {
            afficherErreur(getString(R.string.msg_erreur_champs_obligatoires));
            return;
        }

        if (!URLUtil.isValidUrl(baseUrl) && !Patterns.WEB_URL.matcher(baseUrl).matches() && !baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            afficherErreur(getString(R.string.erreur_format_url_invalide));
            return;
        }

        if(!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")){
             afficherErreur(getString(R.string.erreur_format_url_invalide));
             return;
        }

        Toast.makeText(this, R.string.msg_connexion_en_cours, Toast.LENGTH_SHORT).show();
        lancerConnexion(login, mdp, baseUrl);

    }

    /**
     * Envoie la demande d'authentification.
     *
     * @param login identifiant
     * @param mdp mot de passe
     * @param baseUrl url API
     */
    private void lancerConnexion(String login, String mdp, String baseUrl) {
        authentificationService.seConnecter(
                baseUrl,
                login,
                mdp,
                this::onConnexionSucces,
                this::onConnexionErreur
        );
    }

    /**
     * Traite une connexion réussie.
     *
     * @param utilisateur utilisateur connecté
     */
    private void onConnexionSucces(Utilisateur utilisateur) {
        Toast.makeText(this, R.string.msg_connexion_reussie, Toast.LENGTH_SHORT).show();
        lancerAccueil(utilisateur);
    }

    /**
     * Traite une erreur réseau/HTTP.
     *
     * @param erreur erreur Volley
     */
    private void onConnexionErreur(com.android.volley.VolleyError erreur) {
        String message = getString(R.string.msg_connexion_impossible);
        
        if (erreur != null) {
             if (erreur.networkResponse == null) {
                 message = getString(R.string.erreur_serveur_injoignable_ou_url_incorrecte);
             } else {
                 int code = erreur.networkResponse.statusCode;
                 if (code == 401 || code == 403) {
                     message = getString(R.string.erreur_identifiant_ou_mdp);
                 } else if (code == 404) {
                     message = getString(R.string.erreur_serveur_injoignable_ou_url_incorrecte);
                 } else if (code == 200) {
                     message = getString(R.string.erreur_l_url_ne_pointe_pas_vers_api_valide);
                 } else {
                     ApiService apiService = new ApiService(this);
                     message = apiService.messageLisibleVolley(getString(R.string.msg_connexion_impossible), erreur);
                 }
             }
        }

        afficherErreur(message);
    }

    /**
     * Vérifie que tous les champs sont remplis.
     *
     * @param login identifiant
     * @param mdp mot de passe
     * @param baseUrl url API
     * @return true si valide
     */
    private boolean verifierChamps(String login, String mdp, String baseUrl) {
        boolean ok = true;

        if (login.isEmpty()) {
            ok = false;
        } else if (mdp.isEmpty()) {
            ok = false;
        } else if (baseUrl.isEmpty()) {
            ok = false;
        }

        return ok;
    }

    /**
     * Lit et nettoie le texte d'un champ.
     *
     * @param champ champ à lire
     * @return valeur trim ou chaîne vide
     */
    private String lireChamp(android.widget.TextView champ) {
        String valeur = "";

        if (champ != null) {
            CharSequence texte = champ.getText();

            if (texte != null) {
                valeur = texte.toString().trim();
            }
        }

        return valeur;
    }

    /**
     * Affiche une erreur dans le bandeau.
     *
     * @param message message utilisateur
     */
    private void afficherErreur(String message) {
        bandeauErreur.setText(message);
        bandeauErreur.setVisibility(View.VISIBLE);
    }

    /**
     * Masque le bandeau d'erreur.
     */
    private void masquerErreur() {
        bandeauErreur.setVisibility(View.GONE);
    }

    /**
     * Ouvre l'accueil et ferme l'écran.
     *
     * @param utilisateur utilisateur à passer
     */
    private void lancerAccueil(Utilisateur utilisateur) {
        Intent intent = new Intent(this, AccueilActivite.class);

        if (utilisateur != null) {
            intent.putExtra(getString(R.string.connexion_extra_user_data), utilisateur);
        }

        startActivity(intent);
        finish();
    }

    /**
     * Ouvre le pdf pour l'aide.
     *
     * @param v Vue à passer
     */
    public void onClickAide(View v) {
        // Lancement de l'ouverture du PDF via notre utilitaire
        AideUtilitaire.ouvrirManuel(this);
    }
}