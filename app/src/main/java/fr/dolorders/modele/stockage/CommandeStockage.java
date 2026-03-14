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
 * Enregistre les commandes dans un fichier sur le telephone.
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeStockage {

    /** Service permettant la lecture et l'ecriture de fichiers. */
    private final PreferenceService preferenceService;

    /** Nom du fichier JSON utilise pour stocker les commandes. */
    private final String fichierLocal;

    /**
     * Initialise le gestionnaire de stockage.
     *
     * @param context Contexte Android.
     * @param fichierLocal Nom du fichier de stockage.
     */
    public CommandeStockage(Context context, String fichierLocal) {
        this.preferenceService = new PreferenceService(context);
        this.fichierLocal = fichierLocal;
    }

    /**
     * Ajoute une nouvelle commande dans le fichier local JSON.
     *
     * @param commande La commande a sauvegarder.
     * @throws IOException Erreur lors de l'acces au fichier.
     * @throws JSONException Erreur lors de la manipulation du format JSON.
     */
    public void ajouterCommandeLocal(Commande commande)
            throws IOException, JSONException {
        JSONArray array = chargerTableau(fichierLocal);
        array.put(JsonUtilitaire.ObjetToJsonObject(commande));
        preferenceService.ecrireFichier(fichierLocal, array.toString(4));
    }

    /**
     * Modifie une commande existante dans le fichier local.
     *
     * @param cmdModifiee La commande avec les donnees mises a jour.
     * @throws IOException Erreur d'ecriture.
     * @throws JSONException Erreur de formatage.
     */
    public void modifierCommandeLocal(Commande cmdModifiee)
            throws IOException, JSONException {
        JSONArray array = chargerTableau(fichierLocal);
        JSONArray nouveauTableau = new JSONArray();

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            String idLocal = obj.optString("id_local");

            if (idLocal.equals(cmdModifiee.getIdLocal())) {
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
     * @param nomFichier le nom du fichier a lire.
     * @return un tableau JSON.
     * @throws IOException si probleme de lecture.
     * @throws JSONException si le fichier est mal forme.
     */
    private JSONArray chargerTableau(String nomFichier)
            throws IOException, JSONException {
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
     * Recupere la liste de toutes les commandes enregistrees.
     *
     * @return une liste d'objets Commande.
     * @throws IOException si probleme de lecture.
     * @throws JSONException si probleme de conversion.
     */
    public List<Commande> recupererToutesLesCommandes()
            throws IOException, JSONException {
        List<Commande> liste = new ArrayList<>();
        JSONArray array = chargerTableau(fichierLocal);

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            Commande cmd = JsonUtilitaire.JsonObjectToObjet(obj, Commande.class);
            liste.add(cmd);
        }
        return liste;
    }

    /**
     * Supprime une commande specifique du fichier local.
     *
     * @param idCommande L'identifiant local de la commande a retirer.
     * @throws IOException Erreur d'ecriture.
     * @throws JSONException Erreur de manipulation JSON.
     */
    public void supprimerDansLocal(String idCommande)
            throws IOException, JSONException {
        JSONArray commandes = chargerTableau(fichierLocal);
        JSONArray nouveauTableau = new JSONArray();

        for (int i = 0; i < commandes.length(); i++) {
            JSONObject obj = commandes.getJSONObject(i);
            String idStored = obj.optString("id_local", "");

            if (!idCommande.equals(idStored)) {
                nouveauTableau.put(obj);
            }
        }

        preferenceService.ecrireFichier(fichierLocal, nouveauTableau.toString(4));
    }
}