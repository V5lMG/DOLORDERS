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

    /** Service permettant la lecture et l'écriture de fichiers dans le stockage */
    private final PreferenceService preferenceService;

    /** Nom du fichier JSON utilisé pour stocker les commandes */
    private final String fichierLocal;

    /**
     * Initialise le gestionnaire de stockage.
     * @param context Contexte Android nécessaire pour l'accès aux fichiers.
     * @param fichierLocal Nom du fichier de stockage.
     */
    public CommandeStockage(Context context, String fichierLocal) {
        this.preferenceService = new PreferenceService(context);
        this.fichierLocal = fichierLocal;
    }

    /**
     * Ajoute une nouvelle commande dans le fichier local JSON.
     * @param commande La commande à sauvegarder.
     * @throws IOException Erreur lors de l'accès au fichier.
     * @throws JSONException Erreur lors de la manipulation du format JSON.
     */
    public void ajouterCommandeLocal(Commande commande) throws IOException, JSONException {
        JSONArray array = chargerTableau(fichierLocal);
        array.put(JsonUtilitaire.ObjetToJsonObject(commande));
        preferenceService.ecrireFichier(fichierLocal, array.toString(4));
    }

    /**
     * Modifie une commande existante dans le fichier local.
     * Recherche la commande par son identifiant unique local.
     * @param cmdModifiee La commande avec les données mises à jour.
     * @throws IOException Erreur d'écriture.
     * @throws JSONException Erreur de formatage.
     */
    public void modifierCommandeLocal(Commande cmdModifiee) throws IOException, JSONException {
        JSONArray array = chargerTableau(fichierLocal);
        JSONArray nouveauTableau = new JSONArray();

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            // On compare avec l'ID Local (s'il existe) ou on utilise une autre clé unique
            if (obj.optString("id_local").equals(cmdModifiee.getIdLocal())) {
                nouveauTableau.put(JsonUtilitaire.ObjetToJsonObject(cmdModifiee));
            } else {
                nouveauTableau.put(obj);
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
        JSONArray resultat;
        String contenu = preferenceService.lireFichier(nomFichier);
        
        if (contenu == null || contenu.trim().isEmpty()) {
            resultat = new JSONArray();
        } else {
            resultat = JsonUtilitaire.ObjetToJsonArray(contenu);
        }
        return resultat;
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
     * Supprime une commande spécifique du fichier local.
     * @param idCommande L'identifiant local de la commande à retirer.
     * @throws IOException Erreur d'écriture.
     * @throws JSONException Erreur de manipulation JSON.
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
