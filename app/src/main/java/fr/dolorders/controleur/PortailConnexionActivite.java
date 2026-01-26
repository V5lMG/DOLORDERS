/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * PortailConnexionActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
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

/**
 * Contrôleur principal de l'écran de connexion.
 * <p>
 * Cette activité gère :
 * <ul>
 * <li>L'authentification manuelle (saisie Login/Mdp).</li>
 * <li>L'auto-connexion au démarrage si une session est déjà active (Mode Offline compatible).</li>
 * <li>La délégation des appels réseau à la couche Modèle (Api).</li>
 * </ul>
 * </p>
 *
 * @author THIERRY Erwan
 */
public class PortailConnexionActivite extends AppCompatActivity {

    private EditText inputIdentifiant;
    private EditText inputPassword;
    private AutoCompleteTextView autoCompleteApiUrl;
    private Button aideTexte;
    private Api monApi;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.portail_connexion);

        inputIdentifiant = findViewById(R.id.inputIdentifiant);
        inputPassword = findViewById(R.id.inputPassword);
        autoCompleteApiUrl = findViewById(R.id.autoCompleteApiUrl);
        aideTexte = findViewById(R.id.btnAide);

        // Initialisation de l'API via le Singleton
        monApi = Api.getInstance(this);

        // ---------------------------------------------------------
        // GESTION DE L'AUTO-CONNEXION (Persistance Session)
        // ---------------------------------------------------------
        // On vérifie immédiatement si un token est déjà stocké de manière sécurisée.
        // Cela permet de supporter le mode "Déconnecté" (Avion) demandé au cahier des charges.
        String tokenExistant = monApi.getTokenEnregistre();

        if (tokenExistant != null && !tokenExistant.isEmpty()) {
            /* Log pour DEBUG : Session trouvée */
            // Log.d("DOLORDERS", "Token trouvé au démarrage. Redirection automatique vers l'accueil.");

            // On passe directement à l'écran suivant sans demander les identifiants
            Intent intent = new Intent(this, AccueilActivite.class);
            startActivity(intent);
            finish(); // Empêche l'utilisateur de revenir sur l'écran de connexion avec "Précédent"
            return;   // On arrête l'exécution du onCreate ici
        }

        // Si pas de token, on initialise l'interface pour une connexion manuelle
        setupUI();
        chargerListeUrlsVisuel();
    }

    /**
     * Configuration des écouteurs d'événements de l'interface.
     */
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
     * Charge uniquement la liste d'historique des URLs pour l'affichage (Auto-complétion).
     * (Note: On accède aux préférences en lecture seule pour l'UI).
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
     * Gère le clic sur le bouton "SE CONNECTER".
     * Déclenche la tentative d'authentification auprès de l'API.
     *
     * @param v La vue cliquée (Bouton).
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
            // Encodage des paramètres pour l'URL (gestion des caractères spéciaux)
            identifiant = URLEncoder.encode(identifiant,"UTF-8");
            password = URLEncoder.encode(password,"UTF-8");
        } catch (UnsupportedEncodingException e) { return; }

        Toast.makeText(this, "Connexion...", Toast.LENGTH_SHORT).show();

        // Appel API : On attend juste un résultat booléen (Succès ou Echec)
        monApi.seConnecter(url, identifiant, password, (succes, utilisateur, message) -> {
            if (succes) {
                // Tout est déjà sauvegardé par l'API (Token, URL, Identité), on change juste d'écran
                Toast.makeText(this, "Connexion réussie ✔", Toast.LENGTH_LONG).show();
                // Toast.makeText(this, "Bienvenue " + utilisateur.getNomComplet(), Toast.LENGTH_LONG).show();

                Intent intent = new Intent(this, AccueilActivite.class);
                // On passe l'objet utilisateur pour l'affichage immédiat, bien que l'API l'ait aussi persisté
                intent.putExtra("USER_DATA", utilisateur);

                /* Log pour DEBUG l'objet Utilisateur crée */
                if (utilisateur != null) {
                    Log.i("DOL_DEBUG", "Id : "     + utilisateur.getId());
                    Log.i("DOL_DEBUG", "Login : "  + utilisateur.getLogin());
                    Log.i("DOL_DEBUG", "Nom : "    + utilisateur.getNom());
                    Log.i("DOL_DEBUG", "Prenom : " + utilisateur.getPrenom());
                    Log.i("DOL_DEBUG", "Email : "  + utilisateur.getEmail());
                    Log.i("DOL_DEBUG", "Admin : "  + utilisateur.isAdmin());
                }

                startActivity(intent);
                finish(); // Ferme l'activité de connexion pour ne pas qu'elle reste dans la pile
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