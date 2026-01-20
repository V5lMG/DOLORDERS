/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * PortailConnexionActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import fr.dolorders.R;
import fr.dolorders.modele.Api;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * PortailConnexionActivite est l'activité responsable de l'affichage et de la gestion
 * de l'écran de connexion de l'application DolOrders.
 * <p>
 * Cette activité sert de contrôleur pour permettre à l'utilisateur de saisir
 * ses identifiants et d'initier la procédure d'authentification.
 * </p>
 *
 * <p>Responsabilités principales :</p>
 * <ul>
 *     <li>Afficher le formulaire de connexion</li>
 *     <li>Récupérer les identifiants saisis par l'utilisateur</li>
 *     <li>Appeler la logique de connexion pour valider l'authentification</li>
 *     <li>Rediriger l'utilisateur vers l'écran principal en cas de succès</li>
 *     <li>Afficher les messages d'erreur en cas d'échec</li>
 * </ul>
 *
 * @author THIERRY Erwan
 */
public class PortailConnexionActivite extends AppCompatActivity {

    private EditText inputIdentifiant;
    private EditText inputPassword;
    private AutoCompleteTextView autoCompleteApiUrl;
    private TextView aideTexte;
    private String urlChoisie;
    private Api monApi;

    // Constantes pour les SharedPreferences
    private static final String PREFS_NAME = "DolOrdersPrefs";
    private static final String KEY_URL_LIST = "url_list";
    private static final String SECURE_PREFS_NAME = "SecureTokens";
    private static final String KEY_TOKEN = "api_token";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.portail_connexion);

        // Liaison des composants avec la vue
        inputIdentifiant = findViewById(R.id.inputIdentifiant);
        inputPassword = findViewById(R.id.inputPassword);
        autoCompleteApiUrl = findViewById(R.id.autoCompleteApiUrl);
        aideTexte = findViewById(R.id.aideTexte);

        // Initialisation de l'objet API
        monApi = new Api(this);

        /* Pour page d'aide */
        aideTexte.setClickable(true);
        aideTexte.setFocusable(true);

        aideTexte.setOnClickListener(v ->
                Toast.makeText(this, "Contacte ton administrateur ou le support", Toast.LENGTH_SHORT).show()
        );
        /* Fin pour page d'aide */

        // --- ÉTAPE 1 : Charger la liste des URL au démarrage ---
        chargerListeUrls();
    }

    /**
     * Étape 1 : Charge les URL depuis les SharedPreferences ou utilise les défauts
     */
    private void chargerListeUrls() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        // On récupère le Set ou une liste par défaut si vide
        Set<String> setUrls = prefs.getStringSet(KEY_URL_LIST, new HashSet<>());

        List<String> listeUrls = new ArrayList<>(setUrls);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, listeUrls);

        autoCompleteApiUrl.setAdapter(adapter);
        autoCompleteApiUrl.setOnTouchListener((v, event) -> {
            autoCompleteApiUrl.showDropDown();
            return false;
        });
    }

    /**
     * Étape 2 : Ajoute une nouvelle URL à la liste persistante
     */
    private void sauvegarderNouvelleUrl(String nouvelleUrl) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> setUrls = prefs.getStringSet(KEY_URL_LIST, new HashSet<>());

        // On crée une copie pour pouvoir la modifier (le Set retourné par getStringSet est immuable)
        Set<String> nouveauSet = new HashSet<>(setUrls);

        if (!nouveauSet.contains(nouvelleUrl)) {
            nouveauSet.add(nouvelleUrl);
            // Optionnel : Limiter la taille ici si besoin plus tard
            prefs.edit().putStringSet(KEY_URL_LIST, nouveauSet).apply();

            // On rafraîchit l'adaptateur visuellement
            chargerListeUrls();
        }
    }

    /**
     * Étape 3 : Stockage chiffré du token
     */
    private void stockerTokenChiffre(String token) {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);

            SharedPreferences securePrefs = EncryptedSharedPreferences.create(
                    SECURE_PREFS_NAME,
                    masterKeyAlias,
                    this,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );

            securePrefs.edit().putString(KEY_TOKEN, token).apply();
            Log.d("SECURITY", "Token stocké de manière chiffrée.");

        } catch (GeneralSecurityException | IOException e) {
            Log.e("SECURITY_ERROR", "Impossible de stocker le token : " + e.getMessage());
        }
    }

    /**
     * Méthode de connexion
     */
    public void onClickConnexionUtilisateur(View v) {

        /* Récupération des informations saisies par l’utilisateur */
        String identifiant = inputIdentifiant.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();
        urlChoisie = autoCompleteApiUrl.getText().toString();

        // Validation simple
        if (identifiant.isEmpty()) {
            inputIdentifiant.setError("Identifiant requis");
            inputIdentifiant.setHint("Nouveau identifiant requis");
            return;
        }

        if (password.isEmpty()) {
            inputPassword.setError("Mot de passe requis");
            inputIdentifiant.setHint("Nouveau identifiant requis");
            return;
        }

        if (urlChoisie.isEmpty()) {
            Toast.makeText(this, "Veuillez sélectionner une URL API", Toast.LENGTH_SHORT).show();
            return;
        }

        // ENCODAGE POUR GET (Indispensable pour passer les paramètres dans l'URL)
        try {
            identifiant = URLEncoder.encode(identifiant,"UTF-8");
            password = URLEncoder.encode(password,"UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }

        // CONSTRUCTION DE L'URL POUR LE GET (Les paramètres sont dans l'URL)
        String urlComplete = urlChoisie + "login?login=" + identifiant + "&password=" + password;

        Toast.makeText(this, "Connexion en cours...", Toast.LENGTH_SHORT).show();

        monApi.login(urlComplete, new Api.ApiCallback() {
            @Override
            public void onSuccess(String token, String message) {
                // Log.d("LOGIN", "Token reçu : " + token);

                sauvegarderNouvelleUrl(urlChoisie);

                stockerTokenChiffre(token);

                onLoginSuccess();
            }

            @Override
            public void onError(String errorMessage) {
                // Log.e("LOGIN_ERROR", errorMessage);
                onLoginError();
            }
        });
    }

    /**
     * Action après connexion réussie
     */
    private void onLoginSuccess() {
        Toast.makeText(this, "Connexion réussie ✔", Toast.LENGTH_LONG).show();

        Intent intent = new Intent(this, AccueilActivite.class);
        startActivity(intent);
        finish();
    }

    /**
     * Action en cas d’échec
     */
    private void onLoginError() {
        Toast.makeText(this, "Erreur de connexion !!" +
                "\nVeuillez vérifier vos informations", Toast.LENGTH_LONG).show();
    }

    // Permet d'injecter une API Mockée pour les tests unitaires
    public void setApiForTesting(Api api) {
        this.monApi = api;
    }
}