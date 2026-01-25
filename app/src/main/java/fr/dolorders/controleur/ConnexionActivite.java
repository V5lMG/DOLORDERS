package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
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
import fr.dolorders.modele.stockage.StockageSession;

public class ConnexionActivite extends AppCompatActivity {

    private static final String TAG = "ConnexionActivite";

    private EditText inputIdentifiant;
    private EditText inputMotDePasse;
    private AutoCompleteTextView autoCompleteUrlApi;
    private TextView bandeauErreur;

    private AuthentificationService authentificationService;
    private StockageSession stockageSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.portail_connexion);

        initialiserVues();
        initialiserModele();

        if (sessionExisteDeja()) {
            Log.d(TAG, "Session existante -> redirection accueil");
            lancerAccueil(null);
            return;
        }

        configurerInterface();
        chargerHistoriqueUrls();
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

    private boolean sessionExisteDeja() {
        String token = stockageSession.lireTokenSecurise();
        return token != null && !token.isEmpty();
    }

    private void configurerInterface() {
        autoCompleteUrlApi.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) autoCompleteUrlApi.showDropDown();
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

    // Oeuil pour le mot de passe a faire TODO, Pdp, test
    public void onClickConnexionUtilisateur(View v) {
        masquerErreur();

        String login = inputIdentifiant.getText().toString().trim();
        String mdp = inputMotDePasse.getText().toString().trim();
        String baseUrl = autoCompleteUrlApi.getText().toString().trim();

        if (login.isEmpty() || mdp.isEmpty() || baseUrl.isEmpty()) {
            afficherErreur("Veuillez remplir tous les champs.");
            return;
        }

        Toast.makeText(this, "Connexion en cours...", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "Début connexion, baseUrl=" + baseUrl + ", login=" + login);

        authentificationService.seConnecter(baseUrl, login, mdp, new AuthentificationService.AuthCallback() {
            @Override
            public void onSuccess(Utilisateur utilisateur) {
                Log.d(TAG, "Connexion OK, utilisateur=" + (utilisateur != null ? utilisateur.toString() : "null"));
                Toast.makeText(ConnexionActivite.this, "Connexion réussie", Toast.LENGTH_SHORT).show();
                lancerAccueil(utilisateur);
            }

            @Override
            public void onError(String messageUtilisateur, Exception detail) {
                Log.e(TAG, "Connexion KO: " + messageUtilisateur, detail);
                afficherErreur(messageUtilisateur);
            }
        });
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
        if (utilisateur != null) intent.putExtra("USER_DATA", utilisateur);
        startActivity(intent);
        finish();
    }
}
