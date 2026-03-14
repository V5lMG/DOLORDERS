/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * JsonUtilitaire.java
 */
package fr.dolorders.utilitaire;

import com.google.gson.Gson;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Utilitaire de manipulation JSON.
 * Fournit des méthodes de conversion entre :
 * - objets Java et JSONObject
 * - chaînes JSON et JSONArray
 *
 * @author Valentin Munier-Génie
 */
public final class JsonUtilitaire {

    /** Instance Gson partagée pour la sérialisation. */
    private static final Gson GSON = new Gson();

    /**
     * Constructeur privé pour empêcher l'instanciation.
     */
    private JsonUtilitaire() {
    }

    /**
     * Convertit un objet Java en JSONObject.
     * La conversion s'appuie sur Gson pour la
     * sérialisation de l'objet.
     *
     * @param objet objet à convertir
     * @return JSONObject représentant l'objet
     * @throws JSONException erreur de conversion JSON
     */
    public static JSONObject ObjetToJsonObject(Object objet)
            throws JSONException {
        return new JSONObject(GSON.toJson(objet));
    }

    /**
     * Convertit un objet JSONObject en un objet
     * Java de la classe spécifiée.
     *
     * @param jsonObject L'objet JSON à convertir
     * @param classe     La classe de destination
     * @param <T>        Le type générique de l'objet
     * @return L'objet Java instancié et rempli,
     *         ou null en cas d'erreur
     */
    public static <T> T JsonObjectToObjet(JSONObject jsonObject,
                                          Class<T> classe) {
        if (jsonObject == null) {
            return null;
        }
        return GSON.fromJson(jsonObject.toString(), classe);
    }

    /**
     * Convertit une chaîne JSON en JSONArray.
     * Si la chaîne est nulle ou vide, un tableau
     * JSON vide est retourné.
     *
     * @param contenu contenu JSON à convertir
     * @return JSONArray correspondant au contenu
     * @throws JSONException JSON invalide
     */
    public static JSONArray ObjetToJsonArray(String contenu)
            throws JSONException {
        if (contenu == null || contenu.trim().isEmpty()) {
            return new JSONArray();
        }
        return new JSONArray(contenu);
    }
}