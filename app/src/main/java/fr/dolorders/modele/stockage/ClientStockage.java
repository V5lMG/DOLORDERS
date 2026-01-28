/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ClientStockage.java
 */
package fr.dolorders.modele.stockage;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.utilitaire.FichierUtilitaire;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Stockage des clients sur fichiers internes.
 * Gère :
 * - lecture des fichiers local et importé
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

    /** Contexte Android pour l'accès aux fichiers. */
    private final Context context;

    /** Nom du fichier des clients locaux. */
    private final String fichierLocal;

    /** Nom du fichier des clients importés. */
    private final String fichierImporte;

    /**
     * Construit le service de stockage.
     *
     * @param context contexte Android
     * @param fichierLocal nom du fichier local
     * @param fichierImporte nom du fichier importé
     */
    public ClientStockage(Context context, String fichierLocal,
                          String fichierImporte) {
        this.context = context;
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
        FichierUtilitaire.ecrireFichier(
                context, fichierLocal, locaux.toString()
        );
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
        String contenu = FichierUtilitaire.lireFichier(
                context, nomFichier
        );
        return JsonUtilitaire.ObjetToJsonArray(contenu);
    }

    /**
     * Indique si un tableau contient déjà le client.
     * La comparaison est faite sur :
     * - nom_client
     * - email
     *
     * @param tableau tableau JSON à parcourir
     * @param nouveau client recherché
     * @return true si présent
     * @throws JSONException accès JSON invalide
     */
    private boolean contientClient(JSONArray tableau, Client nouveau) throws JSONException {
        String nomNouveau = nouveau.getNom();
        String mailNouveau = nouveau.getMail();

        boolean existe = false;
        int i = 0;

        while (i < tableau.length()) {
            JSONObject objet = tableau.getJSONObject(i);

            String nom = objet.optString(CLE_JSON_NOM, "");
            String mail = objet.optString(CLE_JSON_MAIL, "");

            if (nomNouveau.equals(nom) && mailNouveau.equals(mail)) {
                existe = true;
            }

            i++;
        }

        return existe;
    }

    /**
     * Persiste la liste complète des clients récupérés depuis Dolibarr.
     * <p>
     * Cette méthode agit comme une mise à jour du cache "Miroir" :
     * <ul>
     * <li>Elle <b>écrase</b> totalement l'ancien fichier des imports (refresh complet).</li>
     * <li>Elle garantit que les clients locaux (créés manuellement sur le mobile) ne sont pas touchés.</li>
     * </ul>
     * </p>
     *
     * @param clientsListe La liste fraîchement téléchargée et parsée depuis l'API.
     * @throws IOException   En cas d'erreur d'accès au stockage interne du téléphone.
     * @throws JSONException Si la conversion d'un objet Client en JSON échoue.
     */
    public void sauvegarderClientsImportes(List<Client> clientsListe) throws IOException, JSONException {
        JSONArray tableau = new JSONArray();

        for (Client client : clientsListe) {
            tableau.put(JsonUtilitaire.ObjetToJsonObject(client));
        }

        // On écrit uniquement dans le fichier dédié aux imports
        FichierUtilitaire.ecrireFichier(context, fichierImporte, tableau.toString());
    }
}
