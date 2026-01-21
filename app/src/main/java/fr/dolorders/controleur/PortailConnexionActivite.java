/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * PortailConnexionActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import fr.dolorders.R;
import fr.dolorders.modele.Api;
import fr.dolorders.modele.Utilisateur;

/**
 * PortailConnexionActivite (Version allégée)
 * Le contrôleur ne gère plus que l'UI et délègue toute la logique à l'API.
 *
 * @author THIERRY Erwan
 */
public class PortailConnexionActivite extends AppCompatActivity {

    private EditText inputIdentifiant;
    private EditText inputPassword;
    private AutoCompleteTextView autoCompleteApiUrl;
    private TextView aideTexte;
    private Api monApi;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.portail_connexion);

        inputIdentifiant = findViewById(R.id.inputIdentifiant);
        inputPassword = findViewById(R.id.inputPassword);
        autoCompleteApiUrl = findViewById(R.id.autoCompleteApiUrl);
        aideTexte = findViewById(R.id.aideTexte);

        // Initialisation de l'API
        monApi = new Api(this);

        setupUI();
        chargerListeUrlsVisuel();
    }

    private void setupUI() {
        aideTexte.setOnClickListener(v ->
                Toast.makeText(this, "Contacte ton administrateur", Toast.LENGTH_SHORT).show()
        );

        autoCompleteApiUrl.setOnTouchListener((v, event) -> {
            autoCompleteApiUrl.showDropDown();
            return false;
        });
    }

    /**
     * Charge uniquement la liste pour l'affichage.
     * (Note: On pourrait même déplacer la récupération de cette liste dans l'API si on voulait aller plus loin)
     */
    private void chargerListeUrlsVisuel() {
        SharedPreferences prefs = getSharedPreferences("DolOrdersPrefs", MODE_PRIVATE);
        Set<String> setUrls = prefs.getStringSet("url_list", new HashSet<>());
        List<String> listeUrls = new ArrayList<>(setUrls);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, listeUrls);
        autoCompleteApiUrl.setAdapter(adapter);
    }

    /**
     * Méthode de connexion simplifiée à l'extrême.
     */
    public void onClickConnexionUtilisateur(View v) {
        String identifiant = inputIdentifiant.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();
        String url = autoCompleteApiUrl.getText().toString();

        if (identifiant.isEmpty() || password.isEmpty() || url.isEmpty()) {
            Toast.makeText(this, "Champs manquants", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            identifiant = URLEncoder.encode(identifiant,"UTF-8");
            password = URLEncoder.encode(password,"UTF-8");
        } catch (UnsupportedEncodingException e) { return; }

        Toast.makeText(this, "Connexion...", Toast.LENGTH_SHORT).show();

        // Appel API : On attend juste un résultat booléen (Succès ou Echec)
        monApi.login(url, identifiant, password, (succes, utilisateur, message) -> {
            if (succes) {
                // Tout est déjà sauvegardé par l'API, on change juste d'écran
                Toast.makeText(this, "Connexion réussie ✔", Toast.LENGTH_LONG).show();
                // Toast.makeText(this, "Bienvenue " + utilisateur.getNomComplet(), Toast.LENGTH_LONG).show();
                Intent intent = new Intent(this, AccueilActivite.class);
                intent.putExtra("USER_DATA", utilisateur);

                /* Log pour DEBUG l'objet Utilisateur crée */
                /*if (utilisateur != null) {
                    Log.i("DOL_DEBUG", "Id : " + utilisateur.getId());
                    Log.i("DOL_DEBUG", "Login : " + utilisateur.getLogin());
                    Log.i("DOL_DEBUG", "Nom : " + utilisateur.getNomComplet());
                    Log.i("DOL_DEBUG", "Prenom : " + utilisateur.getPrenom());
                    Log.i("DOL_DEBUG", "Email : " + utilisateur.getEmail());
                    Log.i("DOL_DEBUG", "Admin : " + utilisateur.isAdmin());
                }*/

                startActivity(intent);
                finish();
            } else {
                // Log.e("API", "Erreur lors de la connexion : " + message);
                Toast.makeText(this, "Erreur : " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Méthode visible uniquement pour les tests.
     * Permet de remplacer la vraie API par un Mock (fausse API).
     */
    @androidx.annotation.VisibleForTesting
    public void setApi(Api api) {
        this.monApi = api;
    }
}