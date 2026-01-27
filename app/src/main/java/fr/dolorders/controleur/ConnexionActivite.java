package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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
import fr.dolorders.modele.stockage.StockageSession;
import fr.dolorders.utilitaire.AideUtilitaire;

public class ConnexionActivite extends AppCompatActivity {

    private EditText inputIdentifiant;
    private EditText inputMotDePasse;
    private AutoCompleteTextView autoCompleteUrlApi;
    private TextView bandeauErreur;

    private StockageSession stockageSession;
    private AuthentificationService authentificationService;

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
     * Définit la page du manuel d'utilisation associée à cet écran spécifique.
     *
     * @return Le numéro de page (7) correspondant à la documentation de cette fonctionnalité.
     */
    protected int getNumeroPageAide() {
        return 7;
    }

    private void initialiserVues() {
        inputIdentifiant = findViewById(R.id.inputIdentifiant);
        inputMotDePasse = findViewById(R.id.inputPassword);
        autoCompleteUrlApi = findViewById(R.id.autoCompleteApiUrl);
        bandeauErreur = findViewById(R.id.txtErreurConnexion);
    }

    private void initialiserModele() {
        stockageSession = new StockageSession(this);
        authentificationService = new AuthentificationService(this, stockageSession);
    }

    private void configurerInterface() {
        autoCompleteUrlApi.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                autoCompleteUrlApi.showDropDown();
            }
        });
    }

    private void chargerHistoriqueUrls() {
        List<String> urls = stockageSession.lireHistoriqueUrlsListe();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                urls
        );

        autoCompleteUrlApi.setAdapter(adapter);
    }

    private void redirigerSiSessionExiste() {
        boolean sessionExiste = sessionExisteDeja();

        if (sessionExiste) {
            lancerAccueil(null);
        }
    }

    private boolean sessionExisteDeja() {
        String token = stockageSession.recupererTokenSecurise();

        boolean existe = false;

        if (token != null) {
            if (!token.isEmpty()) {
                existe = true;
            }
        }

        return existe;
    }

    public void onClickConnexionUtilisateur(View v) {
        masquerErreur();

        String login = lireChamp(inputIdentifiant);
        String mdp = lireChamp(inputMotDePasse);
        String baseUrl = lireChamp(autoCompleteUrlApi);

        boolean champsOk = verifierChamps(login, mdp, baseUrl);

        if (!champsOk) {
            afficherErreur("Veuillez remplir tous les champs.");
        } else {
            Toast.makeText(this, "Connexion en cours...", Toast.LENGTH_SHORT).show();
            lancerConnexion(login, mdp, baseUrl);
        }
    }

    private void lancerConnexion(String login, String mdp, String baseUrl) {
        authentificationService.seConnecter(
                baseUrl,
                login,
                mdp,
                this::onConnexionSucces,
                this::onConnexionErreur
        );
    }

    private void onConnexionSucces(Utilisateur utilisateur) {
        Toast.makeText(this, "Connexion réussie", Toast.LENGTH_SHORT).show();
        lancerAccueil(utilisateur);
    }

    private void onConnexionErreur(com.android.volley.VolleyError erreur) {
        ApiService apiService = new ApiService(this);
        String message = apiService.messageLisibleVolley("Connexion impossible.", erreur);
        afficherErreur(message);
    }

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

    private void afficherErreur(String message) {
        bandeauErreur.setText(message);
        bandeauErreur.setVisibility(View.VISIBLE);
    }

    private void masquerErreur() {
        bandeauErreur.setVisibility(View.GONE);
    }

    private void lancerAccueil(Utilisateur utilisateur) {
        Intent intent = new Intent(this, AccueilActivite.class);

        if (utilisateur != null) {
            intent.putExtra("USER_DATA", utilisateur);
        }

        startActivity(intent);
        finish();
    }

    public void onClickAide(View v) {

        int page = getNumeroPageAide();

        // Lancement de l'ouverture du PDF via notre utilitaire
        AideUtilitaire.ouvrirManuel(this, page);
    }
}