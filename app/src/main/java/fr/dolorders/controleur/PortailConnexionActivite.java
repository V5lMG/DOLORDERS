/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * PortailConnexionActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.util.Log;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

// Import pour connection API
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import fr.dolorders.R;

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
 * @author TODO
 */
public class PortailConnexionActivite extends AppCompatActivity {

    // TODO : Ajouter méthodes pour gérer la connexion et la validation des saisies

    private EditText inputIdentifiant;
    private EditText inputPassword;
    private AutoCompleteTextView autoCompleteApiUrl;
    private TextView aideTexte;

    private String urlChoisie;

    // TODO : Ne pas faire ça comme ça
    /** URL API Dolibarr */
    private static final String URL_DOLIBARR = "https://dolorders.fr/htdocs/api/index.php/";

    // Exemple de liste d'URLs
    private static final String[] URL_SUGGESTIONS = new String[] {
            "https://api.entreprise-production.fr",
            "https://api.entreprise-test.fr",
            "http://192.168.1.50/api",
            "https://dolorders.fr/htdocs/api/index.php/"
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.portail_connexion);

        // Liaison des composants avec la vue
        inputIdentifiant = findViewById(R.id.inputIdentifiant);
        inputPassword = findViewById(R.id.inputPassword);
        autoCompleteApiUrl = findViewById(R.id.autoCompleteApiUrl);
        aideTexte = findViewById(R.id.aideTexte);

        /* Pour page d'aide */
        aideTexte.setClickable(true);
        aideTexte.setFocusable(true);

        aideTexte.setOnClickListener(v ->
                Toast.makeText(this, "Contacte ton administrateur ou le support", Toast.LENGTH_SHORT).show()
        );
        /* Fin pour page d'aide */

        // Création de l'adaptateur avec la liste d'URLs
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, URL_SUGGESTIONS);

        autoCompleteApiUrl.setAdapter(adapter);

        // Optionnel : Afficher la liste dès que l'utilisateur clique sur le champ
        autoCompleteApiUrl.setOnTouchListener((v, event) -> {
            autoCompleteApiUrl.showDropDown();
            return false;
        });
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

        // Création de la requête Volley en GET
        JsonObjectRequest requeteVolley = new JsonObjectRequest(Request.Method.GET, urlComplete, null,
                new Response.Listener<JSONObject>(){
                    @Override
                    public void onResponse(JSONObject reponse) {
                        try {
                            // On vérifie si l'objet "success" existe dans le JSON reçu
                            if (reponse.has("success")) {
                                JSONObject successObject = reponse.getJSONObject("success");

                                int code = successObject.getInt("code");
                                String token = successObject.getString("token");
                                String message = successObject.getString("message");

                                if (code == 200 && !token.isEmpty()) {
                                    // AUTHENTIFICATION RÉUSSIE
                                    Log.d("API_SUCCESS", "Token: " + token);
                                    onLoginSuccess();
                                } else {
                                    onLoginError();
                                }
                            } else {
                                onLoginError();
                            }
                        } catch (JSONException e) {
                            Log.e("JSON_ERROR", e.getMessage());
                            onLoginError();
                        }
                    }
                },
                new Response.ErrorListener(){
                    @Override
                    public void onErrorResponse(VolleyError error){
                        Log.e("VOLLEY_ERROR", error.toString());
                        onLoginError();
                    }
                });

        // Envoi de la requête
        RequestQueue queue = Volley.newRequestQueue(this);
        queue.add(requeteVolley);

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
}