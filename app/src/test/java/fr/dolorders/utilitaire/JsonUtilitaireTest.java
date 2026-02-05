/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * JsonUtilitaireTest.java
 */
package fr.dolorders.utilitaire;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

/**
 * Tests unitaires pour JsonUtilitaire.
 * Verifie la conversion bidirectionnelle entre Objets Java et JSON.
 */
public class JsonUtilitaireTest {

    /**
     * Verifie la conversion d'un POJO vers un JSONObject.
     */
    @Test
    public void ObjetToJsonObject_SerialiseCorrectement() throws JSONException {
        UtilisateurTest user = new UtilisateurTest("Dupont", 30);

        JSONObject json = JsonUtilitaire.ObjetToJsonObject(user);

        assertNotNull(json);
        assertEquals("Dupont", json.getString("nom"));
        assertEquals(30, json.getInt("age"));
    }

    /**
     * Verifie la conversion d'un JSONObject vers un POJO (Generique).
     */
    @Test
    public void JsonObjectToObjet_DeserialiseCorrectement() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("nom", "Martin");
        json.put("age", 25);

        UtilisateurTest resultat = JsonUtilitaire.JsonObjectToObjet(json, UtilisateurTest.class);

        assertNotNull(resultat);
        assertEquals("Martin", resultat.getNom());
        assertEquals(25, resultat.getAge());
    }

    /**
     * Verifie qu'un JSON null retourne un objet null sans planter.
     */
    @Test
    public void JsonObjectToObjet_RetourneNull_SiJsonNull() {
        UtilisateurTest resultat = JsonUtilitaire.JsonObjectToObjet(null, UtilisateurTest.class);
        assertNull(resultat);
    }

    /**
     * Verifie la creation d'un JSONArray depuis une chaine valide.
     */
    @Test
    public void ObjetToJsonArray_ParseChaineValide() throws JSONException {
        String jsonString = "[{\"id\":10}, {\"id\":20}]";

        JSONArray array = JsonUtilitaire.ObjetToJsonArray(jsonString);

        assertNotNull(array);
        assertEquals(2, array.length());
        assertEquals(20, array.getJSONObject(1).getInt("id"));
    }

    /**
     * Verifie que les chaines vides ou nulles retournent un tableau vide.
     */
    @Test
    public void ObjetToJsonArray_RetourneVide_SiInvalide() throws JSONException {
        assertEquals(0, JsonUtilitaire.ObjetToJsonArray(null).length());
        assertEquals(0, JsonUtilitaire.ObjetToJsonArray("").length());
        assertEquals(0, JsonUtilitaire.ObjetToJsonArray("   ").length());
    }

    /**
     * Classe interne pour les besoins du test.
     */
    private static class UtilisateurTest {
        private String nom;
        private int age;

        // Constructeur requis pour la serialisation
        public UtilisateurTest() {}

        public UtilisateurTest(String nom, int age) {
            this.nom = nom;
            this.age = age;
        }

        public String getNom() { return nom; }
        public int getAge() { return age; }
    }
}