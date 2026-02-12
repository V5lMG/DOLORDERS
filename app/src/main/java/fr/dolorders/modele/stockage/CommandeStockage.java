/*
 * Pas de copyright ni de droit d'auteur    05/02/2026
 * CommandeStockage.java
 */

package fr.dolorders.modele.stockage;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.service.PreferenceService;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Cette classe s'occupe d'enregistrer les commandes dans un fichier sur le téléphone.
 * Elle permet de :
 * - Ajouter une nouvelle commande dans le fichier.
 * - Lire le fichier pour récupérer la liste des commandes.
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeStockage {
    private final PreferenceService preferenceService;
    private final String fichierLocal;

    /**
     * Initialise le gestionnaire de stockage.
     *
     * @param context nécessaire pour accéder aux fichiers de l'application.
     * @param fichierLocal le nom du fichier.
     */
    public CommandeStockage(Context context, String fichierLocal) {
        this.preferenceService = new PreferenceService(context);
        this.fichierLocal = fichierLocal;
    }

    /**
     * Enregistre une commande dans le fichier local.
     * La méthode récupère d'abord les commandes existantes, ajoute la nouvelle,
     * puis sauvegarde le tout dans le fichier.
     *
     * @param commande la commande à sauvegarder.
     * @throws IOException si problème d'écriture dans le fichier.
     * @throws JSONException si problème de transformation en JSON.
     */
    public void ajouterCommandeLocal(Commande commande) throws IOException, JSONException {
        JSONArray array = chargerTableau(fichierLocal);
        array.put(JsonUtilitaire.ObjetToJsonObject(commande));
        preferenceService.ecrireFichier(fichierLocal, array.toString(4));
    }

    public void modifierCommandeLocal(Commande cmdModifiee) throws IOException, JSONException {
        JSONArray array = chargerTableau(fichierLocal);
        JSONArray nouveauTableau = new JSONArray();

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            // On compare avec l'ID Local (s'il existe) ou on utilise une autre clé unique
            if (obj.optString("id_local").equals(cmdModifiee.getIdLocal())) {
                nouveauTableau.put(JsonUtilitaire.ObjetToJsonObject(cmdModifiee)); // Remplacement
            } else {
                nouveauTableau.put(obj); // Conservation
            }
        }
        preferenceService.ecrireFichier(fichierLocal, nouveauTableau.toString(4));
    }

    /**
     * Lit le fichier et renvoie son contenu sous forme de tableau JSON.
     *
     * @param nomFichier le nom du fichier à lire.
     * @return un tableau JSON (vide si le fichier n'existe pas).
     * @throws IOException si problème de lecture.
     * @throws JSONException si le fichier est mal formé.
     */
    private JSONArray chargerTableau(String nomFichier) throws IOException, JSONException {
        String contenu = preferenceService.lireFichier(nomFichier);
        if (contenu == null || contenu.trim().isEmpty()) {
            return new JSONArray();
        }
        return JsonUtilitaire.ObjetToJsonArray(contenu);
    }

    /**
     * Récupère la liste de toutes les commandes enregistrées sur le téléphone.
     *
     * @return une liste d'objets Commande.
     * @throws IOException si problème de lecture.
     * @throws JSONException si problème de conversion.
     */
    public List<Commande> recupererToutesLesCommandes() throws IOException, JSONException {
        List<Commande> liste = new ArrayList<>();
        JSONArray array = chargerTableau(fichierLocal);

        for (int i = 0; i < array.length(); i++) {
            Commande cmd = JsonUtilitaire.JsonObjectToObjet(array.getJSONObject(i), Commande.class);
            liste.add(cmd);
        }
        return liste;
    }

    /**
     * Supprime une commande du fichier local en fonction de son ID local.
     * * @param idCommande L'identifiant unique local de la commande à supprimer
     * @throws IOException Erreur d'écriture
     * @throws JSONException Erreur de manipulation JSON
     */
    public void supprimerDansLocal(String idCommande) throws IOException, JSONException {
        JSONArray commandes = chargerTableau(fichierLocal);
        JSONArray nouveauTableau = new JSONArray();

        for (int i = 0; i < commandes.length(); i++) {
            JSONObject obj = commandes.getJSONObject(i);

            if (!idCommande.equals(obj.optString("id_local", ""))) {
                nouveauTableau.put(obj);
            }
        }

        preferenceService.ecrireFichier(fichierLocal, nouveauTableau.toString(4));
    }
}
