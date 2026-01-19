/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * LoginController.java
 */
package fr.dolorders.controller;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

// Import pour connection API
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONException;
import org.json.JSONObject;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import fr.dolorders.R;

/**
 * Activité de connexion
 */
public class PortailConnexionActivite extends AppCompatActivity {

    private EditText inputIdentifiant;
    private EditText inputPassword;
    private Spinner spinnerApiUrl;
    private TextView aideTexte;

    // TODO : Ne pas faire ça comme ça
    /** URL API Dolibarr */
    private static final String URL_DOLIBARR = "https://dolorders.fr/htdocs/admin/index.php";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.portail_connexion);

        // Liaison des composants avec la vue
        inputIdentifiant = findViewById(R.id.inputIdentifiant);
        inputPassword = findViewById(R.id.inputPassword);
        spinnerApiUrl = findViewById(R.id.spinnerApiUrl);
        aideTexte = findViewById(R.id.aideTexte);

        /* Pour page d'aide */
        aideTexte.setClickable(true);
        aideTexte.setFocusable(true);

        aideTexte.setOnClickListener(v ->
                Toast.makeText(this, "Contacte ton administrateur ou le support", Toast.LENGTH_SHORT).show()
        );
        /* Fin pour page d'aide */
    }

    /**
     * Méthode de connexion
     */
    public void connecterUtilisateur(View bouton) {

        /* Récupération des informations saisies par l’utilisateur */
        String identifiant = inputIdentifiant.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();
        String apiUrl = spinnerApiUrl.getSelectedItem() != null
                ? spinnerApiUrl.getSelectedItem().toString()
                : "";
        // boolean isCorrect = true;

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

        if (apiUrl.isEmpty()) {
            Toast.makeText(this, "Veuillez sélectionner une URL API", Toast.LENGTH_SHORT).show();
            return;
        }

        // TODO : appel API ici + mettre variable isCorrect à false si NOK
        try {
            identifiant = URLEncoder.encode(inputIdentifiant.getText().toString(),"UTF-8");
            password = URLEncoder.encode(inputPassword.getText().toString(),"UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }

        // Corps de la requête (Payload)
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("login", identifiant);
            jsonBody.put("password", password);
            jsonBody.put("sourceapplication", "DolOrdersApp"); // Optionnel, mais bonne pratique
        } catch (JSONException e) {
            e.printStackTrace();
            return;
        }

        Toast.makeText(this,"Connexion en cours...\n" + identifiant + "\n" + apiUrl, Toast.LENGTH_SHORT).show();
        JsonObjectRequest requeteVolley = new JsonObjectRequest(Request.Method.POST, URL_DOLIBARR, jsonBody,
        new Response.Listener<JSONObject>(){
            @Override
            public void onResponse(JSONObject reponse) {
                try {
                    // 1. VÉRIFIER L'OBJET PARENT 'success'
                    if (reponse.has("success")) {
                        JSONObject successObject = reponse.getJSONObject("success");

                        // 2. EXTRAIRE LE TOKEN et le CODE HTTP (vérification)
                        int code = successObject.getInt("code"); // Devrait être 200
                        String token = successObject.getString("token");
                        String message = successObject.getString("message");

                        if (code == 200 && !token.isEmpty()) {
                            // AUTHENTIFICATION RÉUSSIE
                            // L'API Key/Token est disponible

                            // TODO: Sauvegarder l'apiKey/token (SharedPreferences)
                            System.out.println("API Token obtenu: " + token);
                            onLoginSuccess();

                        } else {
                            // L'API a répondu avec l'objet 'success', mais le code ou le token sont invalides
                            // TODO : Faire messsage erreur
                            // onLoginError("Échec de l'authentification: " + message);
                        }
                    } else {
                        // Si l'objet 'success' n'est pas présent, c'est une erreur.
                        // L'API renvoie peut-être { "error": {...} }
                        // TODO : Faire message erreur
                        // String message = reponse.optString("message", "Réponse API inattendue ou identifiants invalides.");
                        // onLoginError(message);
                    }
                } catch (JSONException e) {
                    // Erreur lors du parsing JSON
                    // TODO : Faire message erreur
                    // onLoginError("Erreur de lecture de la réponse API: " + e.getMessage());
                }
            }
        },
        new Response.ErrorListener(){
            @Override
            public void onErrorResponse(VolleyError error){
                // TODO : Faire message d'erreur explicite
            }
        });



//        if (isCorrect) {
//            // Exemple de succès
//            onLoginSuccess();
//        } else {
//            onLoginError();
//        }
    }

    /**
     * Action après connexion réussie
     */
    private void onLoginSuccess() {
        Toast.makeText(this, "Connexion réussie ✔", Toast.LENGTH_LONG).show();

        // TODO: lancer une nouvelle Activity
        // Intent intent = new Intent(this, HomeActivity.class);
        // startActivity(intent);
        // finish();
    }

    /**
     * Action en cas d’échec
     */
    private void onLoginError() {
        Toast.makeText(this, "Erreur de connexion !!" +
                "\nVeuillez vérifier vos informations", Toast.LENGTH_LONG).show();
    }
}
