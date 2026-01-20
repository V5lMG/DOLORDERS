/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * Api.java
 */
package fr.dolorders.modele;

import android.content.Context;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Api est la classe responsable de la communication entre l'application DolOrders
 * et le serveur Dolibarr.
 * <p>
 * Cette classe centralise les appels réseau nécessaires à la récupération,
 * l'envoi ou la mise à jour des données, qu'il s'agisse des utilisateurs,
 * des clients ou des commandes.
 * </p>
 *
 * @author TODO
 */
public class Api {

    private Context context;

    private RequestQueue queue;

    /** Interface pour gérer le retour de l'appel */
    public interface ApiCallback {
        void onSuccess(String token, String message);
        void onError(String errorMessage);
    }

    public Api(Context context) {
        this.queue = Volley.newRequestQueue(context);
    }

    /**
     * Procède à l'authentification de l'utilisateur auprès de l'API Dolibarr via une requête GET.
     * <p>
     * Cette méthode construit l'appel réseau de manière asynchrone. Le résultat est retourné
     * via l'interface {@link ApiCallback}. En cas de succès (HTTP 200 et présence d'un token),
     * les données sont parsées et transmises au callback.
     * </p>
     *
     * @param urlComplete L'URL formatée incluant le endpoint 'login' et les paramètres
     * d'authentification encodés (login et password).
     * @param callback    L'interface de retour pour traiter le succès ou l'échec de
     * l'opération. Ne doit pas être null.
     * @see <a href="https://wiki.dolibarr.org/index.php/Module_Web_Services_REST_API">Documentation API Dolibarr</a>
     */
    public void login(String urlComplete, final ApiCallback callback) {
        JsonObjectRequest requeteVolley = new JsonObjectRequest(Request.Method.GET, urlComplete, null,
                response -> {
                    try {
                        // On centralise le parsing JSON ici
                        if (response.has("success")) {
                            JSONObject successObject = response.getJSONObject("success");
                            int code = successObject.getInt("code");
                            String token = successObject.getString("token");
                            String message = successObject.getString("message");

                            if (code == 200 && !token.isEmpty()) {
                                callback.onSuccess(token, message);
                            } else {
                                callback.onError("Code d'erreur : " + code);
                            }
                        } else {
                            callback.onError("Format de réponse invalide");
                        }
                    } catch (JSONException e) {
                        callback.onError("Erreur de lecture des données");
                    }
                },
                error -> callback.onError("Problème réseau : " + error.getMessage())
        );

        queue.add(requeteVolley);
    }
}
    // TODO : Ajouter méthodes pour effectuer les appels API (GET, POST, etc.)
    // TODO : Gérer l'URL du serveur et les paramètres d'authentification
