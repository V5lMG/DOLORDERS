/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * ClientStockage.java
 */
package fr.dolorders.modele.stockage;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.FichierService;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Stockage des clients sur fichiers internes.
 * Gère :
 * - lecture des fichiers local et importé via FichierService
 * - détection de doublon (nom + mail)
 * - ajout d'un client dans le fichier local
 *
 * @author Valentin Munier-Génie
 */
public class ClientStockage {

    /** Clé JSON pour le nom du client. */
    private static final String CLE_JSON_NOM = "nom_client";

    /** Clé JSON pour le mail du client. */
    private static final String CLE_JSON_MAIL = "email";

    /** Service de gestion des fichiers (I/O). */
    private final FichierService fichierService;

    /** Nom du fichier des clients locaux. */
    private final String fichierLocal;

    /** Nom du fichier des clients importés. */
    private final String fichierImporte;

    /**
     * Construit le service de stockage.
     *
     * @param context contexte Android (pour initialiser FichierService)
     * @param fichierLocal nom du fichier local
     * @param fichierImporte nom du fichier importé
     */
    public ClientStockage(Context context, String fichierLocal,
                          String fichierImporte) {
        this.fichierService = new FichierService(context);
        this.fichierLocal = fichierLocal;
        this.fichierImporte = fichierImporte;
    }

    /**
     * Vérifie si un client est déjà présent.
     * Un client est considéré comme identique si :
     * - nom identique
     * - mail identique
     *
     * @param client client à vérifier
     * @return true si présent en local ou importé
     * @throws IOException erreur de lecture fichier
     * @throws JSONException erreur de parsing JSON
     */
    public boolean clientExisteDeja(Client client) throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        JSONArray importes = chargerTableau(fichierImporte);

        boolean presentLocal = contientClient(locaux, client);
        boolean presentImporte = contientClient(importes, client);

        return presentLocal || presentImporte;
    }

    /**
     * Ajoute un client dans le fichier local.
     *
     * @param client client à ajouter
     * @throws IOException erreur d'écriture fichier
     * @throws JSONException erreur de conversion JSON
     */
    public void ajouterDansLocal(Client client) throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        locaux.put(JsonUtilitaire.ObjetToJsonObject(client));
        fichierService.ecrireFichier(fichierLocal, locaux.toString());
    }

    /**
     * Charge un fichier et le convertit en JSONArray.
     *
     * @param nomFichier fichier à lire
     * @return tableau JSON des clients
     * @throws IOException erreur de lecture fichier
     * @throws JSONException JSON invalide
     */
    private JSONArray chargerTableau(String nomFichier) throws IOException, JSONException {
        String contenu = fichierService.lireFichier(nomFichier);

        return JsonUtilitaire.ObjetToJsonArray(contenu);
    }

    /**
     * Indique si un tableau contient déjà le client.
     * La comparaison est faite sur le nom et l'email (insensible à la casse).
     *
     * @param tableau Le tableau JSON à parcourir
     * @param nouveau Le client recherché
     * @return Vrai si le client est présent, Faux sinon
     * @throws JSONException Si une erreur survient lors de la lecture du JSON
     */
    private boolean contientClient(JSONArray tableau, Client nouveau) throws JSONException {
        boolean existe = false;

        String nomNouveau = nouveau.getNom();
        if (nomNouveau == null) {
            nomNouveau = "";
        }

        String mailNouveau = nouveau.getMail();
        if (mailNouveau == null) {
            mailNouveau = "";
        }

        int i = 0;
        int taille = tableau.length();

        while (i < taille && !existe) {
            JSONObject objet = tableau.getJSONObject(i);

            String nom = objet.optString(CLE_JSON_NOM, "");
            String mail = objet.optString(CLE_JSON_MAIL, "");

            if (nomNouveau.equalsIgnoreCase(nom) && mailNouveau.equalsIgnoreCase(mail)) {
                existe = true;
            }

            i++;
        }

        return existe;
    }
}