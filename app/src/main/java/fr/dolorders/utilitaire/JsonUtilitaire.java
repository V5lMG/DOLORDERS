package fr.dolorders.utilitaire;

import com.google.gson.Gson;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class JsonUtilitaire {

    private static final Gson GSON = new Gson();

    private JsonUtilitaire() {
    }

    public static JSONObject toJsonObject(Object objet) throws JSONException {
        return new JSONObject(GSON.toJson(objet));
    }

    public static JSONArray toJsonArray(String contenu) throws JSONException {
        if (contenu == null || contenu.trim().isEmpty()) {
            return new JSONArray();
        }
        return new JSONArray(contenu);
    }
}