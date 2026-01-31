/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * JsonUtilitaireTest.java
 */
package fr.dolorders.utilitaire;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

/**
 * Tests unitaires purs (JVM) pour JsonUtilitaire.
 * S'appuie sur la librairie 'org.json' (ajoutée en testImplementation)
 * pour valider la sérialisation/désérialisation sans émulateur Android.
 */
public class JsonUtilitaireTest {

    @Test
    public void ObjetToJsonObject_SerialiseCorrectementUnPOJO() throws JSONException {
        // Préparation d'un objet simple
        UtilisateurTest user = new UtilisateurTest("Dupont", 30);

        // Action
        JSONObject json = JsonUtilitaire.ObjetToJsonObject(user);

        // Vérification
        assertNotNull(json);
        assertEquals("Dupont", json.getString("nom"));
        assertEquals(30, json.getInt("age"));
    }

    @Test(expected = JSONException.class)
    public void ObjetToJsonObject_LanceException_SiObjetNull() throws JSONException {
        // Gson transforme null en "null" (string),
        // mais new JSONObject("null") lance une JSONException.
        JsonUtilitaire.ObjetToJsonObject(null);
    }

    @Test
    public void ObjetToJsonArray_ParseCorrectementUneChaineValide() throws JSONException {
        String jsonString = "[{\"id\":1}, {\"id\":2}]";

        JSONArray array = JsonUtilitaire.ObjetToJsonArray(jsonString);

        assertNotNull(array);
        assertEquals(2, array.length());
        assertEquals(1, array.getJSONObject(0).getInt("id"));
    }

    @Test
    public void ObjetToJsonArray_RetourneVide_SiChaineNull() throws JSONException {
        JSONArray array = JsonUtilitaire.ObjetToJsonArray(null);

        assertNotNull(array);
        assertEquals(0, array.length());
    }

    @Test
    public void ObjetToJsonArray_RetourneVide_SiChaineVide() throws JSONException {
        JSONArray array = JsonUtilitaire.ObjetToJsonArray("");

        assertNotNull(array);
        assertEquals(0, array.length());
    }

    @Test
    public void ObjetToJsonArray_RetourneVide_SiChaineEspaces() throws JSONException {
        JSONArray array = JsonUtilitaire.ObjetToJsonArray("   ");

        assertNotNull(array);
        assertEquals(0, array.length());
    }

    @Test(expected = JSONException.class)
    public void ObjetToJsonArray_LanceException_SiFormatInvalide() throws JSONException {
        // Une accolade ouvrante n'est pas un tableau valide
        String jsonInvalide = "{ \"cle\": \"valeur\" }";

        JsonUtilitaire.ObjetToJsonArray(jsonInvalide);
    }

    /**
     * Classe interne simple (POJO) pour tester la sérialisation Gson.
     */
    private static class UtilisateurTest {
        private String nom;
        private int age;

        public UtilisateurTest(String nom, int age) {
            this.nom = nom;
            this.age = age;
        }
    }
}