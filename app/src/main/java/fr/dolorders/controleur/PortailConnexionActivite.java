/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * PortailConnexionActivite.java
 */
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

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import fr.dolorders.R;
import fr.dolorders.modele.PortailConnexionApi;
import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.utilitaire.FichierUtilitaire;

/**
 * Contrôleur de l'écran de connexion (Vue).
 * <p>
 * Rôle :
 * <ul>
 * <li>Gérer les interactions utilisateur (clics, saisies).</li>
 * <li>Vérifier l'état de la session au démarrage (via FichierUtilitaire).</li>
 * <li>Déléguer la logique de connexion au Modèle (PortailConnexionApi).</li>
 * <li>Naviguer vers l'Accueil en cas de succès.</li>
 * </ul>
 * </p>
 *
 * @author THIERRY Erwan
 */
public class PortailConnexionActivite extends AppCompatActivity {

    // --- Éléments graphiques ---
    private EditText inputIdentifiant;
    private EditText inputPassword;
    private AutoCompleteTextView autoCompleteApiUrl;
    private TextView aideTexte;

    // --- Modèle métier ---
    private PortailConnexionApi portailApi;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.portail_connexion);

        // Liaison des vues
        inputIdentifiant = findViewById(R.id.inputIdentifiant);
        inputPassword = findViewById(R.id.inputPassword);
        autoCompleteApiUrl = findViewById(R.id.autoCompleteApiUrl);
        aideTexte = findViewById(R.id.aideTexte);

        // Initialisation du Modèle Métier
        portailApi = new PortailConnexionApi(this);

        // ---------------------------------------------------------
        // GESTION DE L'AUTO-CONNEXION (Persistance Session)
        // ---------------------------------------------------------
        verifierSessionExistante();

        // Si pas de session, on configure l'interface
        setupUI();
        chargerHistoriqueUrls();
    }

    /**
     * Vérifie si un token est déjà présent (Support Mode Hors-Ligne/Auto-login).
     * Si oui, redirige immédiatement vers l'accueil.
     */
    private void verifierSessionExistante() {
        // On utilise FichierUtilitaire pour vérifier la présence du token sécurisé
        String tokenExistant = FichierUtilitaire.lireTokenSecurise(this);

        if (tokenExistant != null && !tokenExistant.isEmpty()) {
            Log.d("DOLORDERS", "Auto-login : Token trouvé. Redirection immédiate.");
            lancerAccueil(null); // null car l'accueil rechargera les infos depuis les préférences
        }
    }

    /**
     * Configuration des écouteurs d'événements de l'interface.
     */
    private void setupUI() {
        aideTexte.setOnClickListener(v ->
                Toast.makeText(this, "Contacte ton administrateur", Toast.LENGTH_SHORT).show()
        );

        // Affiche la liste déroulante dès qu'on touche le champ URL
        autoCompleteApiUrl.setOnTouchListener((v, event) -> {
            autoCompleteApiUrl.showDropDown();
            return false;
        });
    }

    /**
     * Charge l'historique des URLs depuis FichierUtilitaire pour l'auto-complétion.
     */
    private void chargerHistoriqueUrls() {
        // Appel à la couche Utilitaire (plus de SharedPreferences en direct ici)
        Set<String> setUrls = FichierUtilitaire.getHistoriqueUrls(this);
        List<String> listeUrls = new ArrayList<>(setUrls);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, listeUrls);
        autoCompleteApiUrl.setAdapter(adapter);
    }

    /**
     * Action du bouton "SE CONNECTER".
     *
     * @param v La vue cliquée.
     */
    public void onClickConnexionUtilisateur(View v) {
        String identifiant = inputIdentifiant.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();
        String url = autoCompleteApiUrl.getText().toString().trim();

        // Validation basique des champs
        if (identifiant.isEmpty() || password.isEmpty() || url.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
            return;
        }

        // Encodage des paramètres (ex: espaces, caractères spéciaux) pour l'URL
        try {
            identifiant = URLEncoder.encode(identifiant, "UTF-8");
            password = URLEncoder.encode(password, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            Log.e("Encodage", "Erreur encodage UTF-8", e);
            return;
        }

        Toast.makeText(this, "Connexion en cours...", Toast.LENGTH_SHORT).show();

        // Appel au Modèle pour la connexion
        portailApi.seConnecter(url, identifiant, password, new PortailConnexionApi.ConnexionListener() {
            @Override
            public void onSucces(Utilisateur utilisateur) {
                // Le modèle a déjà tout sauvegardé (Token, Identité, URL).
                // On peut lancer l'accueil.
                Toast.makeText(PortailConnexionActivite.this, "Connexion réussie ✔", Toast.LENGTH_SHORT).show();
                lancerAccueil(utilisateur);
            }

            @Override
            public void onErreur(String message) {
                // Gestion des erreurs UI
                Toast.makeText(PortailConnexionActivite.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Lance l'activité d'accueil et ferme l'écran de connexion.
     *
     * @param utilisateur Les données de l'utilisateur (peut être null en auto-login).
     */
    private void lancerAccueil(Utilisateur utilisateur) {
        Intent intent = new Intent(this, AccueilActivite.class);

        // Si on vient de se connecter manuellement, on passe l'objet pour affichage immédiat
        if (utilisateur != null) {
            intent.putExtra("USER_DATA", utilisateur);

            // Logs de debug
            Log.i("DOL_DEBUG", "Connexion User : " + utilisateur.getLogin());
        }

        startActivity(intent);
        finish(); // Empêche le retour arrière vers la connexion
    }
}