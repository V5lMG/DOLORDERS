/*
 * Pas de copyright ni de droit d'auteur    05/02/2026
 * CommandeStockage.java
 */

package fr.dolorders.modele.stockage;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.service.FichierService;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Cette classe s'occupe d'enregistrer les commandes dans un fichier sur le téléphone.
 * <p>
 * Elle permet de :
 * - Ajouter une nouvelle commande dans le fichier.
 * - Lire le fichier pour récupérer la liste des commandes.
 * </p>
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeStockage {
    private final FichierService fichierService;
    private final String nomFichierLocal;

    /**
     * Initialise le gestionnaire de stockage.
     *
     * @param context nécessaire pour accéder aux fichiers de l'application.
     * @param nomFichierLocal le nom du fichier.
     */
    public CommandeStockage(Context context, String nomFichierLocal) {
        this.fichierService = new FichierService(context);
        this.nomFichierLocal = nomFichierLocal;
    }

    /**
     * Enregistre une commande dans le fichier local.
     * <p>
     * La méthode récupère d'abord les commandes existantes, ajoute la nouvelle,
     * puis sauvegarde le tout dans le fichier.
     * </p>
     *
     * @param commande la commande à sauvegarder.
     * @throws IOException si problème d'écriture dans le fichier.
     * @throws JSONException si problème de transformation en JSON.
     */
    public void ajouterCommandeLocal(Commande commande) throws IOException, JSONException {
        JSONArray array = chargerTableau(nomFichierLocal);
        array.put(JsonUtilitaire.ObjetToJsonObject(commande));
        fichierService.ecrireFichier(nomFichierLocal, array.toString(4));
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
        String contenu = fichierService.lireFichier(nomFichier);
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
        JSONArray array = chargerTableau(nomFichierLocal);

        for (int i = 0; i < array.length(); i++) {
            Commande cmd = JsonUtilitaire.JsonObjectToObjet(array.getJSONObject(i), Commande.class);
            liste.add(cmd);
        }
        return liste;
    }
}
