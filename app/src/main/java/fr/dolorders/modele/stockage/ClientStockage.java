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
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.PreferenceService;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Stockage des clients sur fichiers internes.
 * Gère :
 * - lecture des fichiers local et importé via PreferenceService
 * - détection de doublon (nom + mail)
 * - ajout d'un client dans le fichier local
 *
 * @author Valentin Munier-Génie
 */
public class ClientStockage {

    /** Service de gestion des fichiers (I/O). */
    private final PreferenceService preferenceService;

    /** Nom du fichier des clients locaux. */
    private final String fichierLocal;

    /** Nom du fichier des clients importés. */
    private final String fichierImporte;

    /**
     * Construit le service de stockage.
     *
     * @param context contexte Android (pour initialiser PreferenceService)
     * @param fichierLocal nom du fichier local
     * @param fichierImporte nom du fichier importé
     */
    public ClientStockage(Context context, String fichierLocal,
                          String fichierImporte) {
        this.preferenceService = new PreferenceService(context);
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
        preferenceService.ecrireFichier(fichierLocal, locaux.toString(4));
    }

    /**
     * Supprime un client du fichier local en fonction de son ID.
     * * @param idClient L'identifiant unique du client à supprimer
     * @throws IOException Erreur d'écriture
     * @throws JSONException Erreur de manipulation JSON
     */
    public void supprimerDansLocal(String idClient) throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        JSONArray nouveauTableau = new JSONArray();

        for (int i = 0; i < locaux.length(); i++) {
            JSONObject obj = locaux.getJSONObject(i);
            if (!idClient.equals(obj.optString("id", ""))) {
                nouveauTableau.put(obj);
            }
        }

        preferenceService.ecrireFichier(fichierLocal, nouveauTableau.toString(4));
    }

    /**
     * Modifie un client existant dans le fichier local.
     * Parcourt le tableau pour trouver l'ID correspondant et remplace l'objet.
     *
     * @param clientModifie Le client avec les nouvelles informations
     * @throws IOException   Erreur lors de l'écriture du fichier
     * @throws JSONException Erreur lors de la manipulation du JSON
     */
    public void modifierDansLocal(Client clientModifie) throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        JSONArray nouveauTableau = new JSONArray();

        String idCible = clientModifie.getId();
        boolean trouve = false;

        for (int i = 0; i < locaux.length(); i++) {
            JSONObject clientJson = locaux.getJSONObject(i);

            if (idCible.equals(clientJson.optString("id", ""))) {
                nouveauTableau.put(JsonUtilitaire.ObjetToJsonObject(clientModifie));
                trouve = true;
            } else {
                nouveauTableau.put(clientJson);
            }
        }

        if (!trouve) {
            nouveauTableau.put(JsonUtilitaire.ObjetToJsonObject(clientModifie));
        }

        preferenceService.ecrireFichier(fichierLocal, nouveauTableau.toString(4));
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
        String contenu = preferenceService.lireFichier(nomFichier);

        if (contenu == null || contenu.trim().isEmpty()) {
            return new JSONArray();
        }

        return JsonUtilitaire.ObjetToJsonArray(contenu);
    }

    /**
     * Lit le fichier local et convertit le JSONArray en List<Client>.
     */
    public List<Client> recupererListeComplete() throws IOException, JSONException {
        List<Client> liste = new ArrayList<>();
        JSONArray array = chargerTableau(fichierLocal);

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            Client client = JsonUtilitaire.JsonObjectToObjet(obj, Client.class);
            liste.add(client);
        }
        return liste;
    }

    /**
     * Lit le fichier des clients importés et convertit le JSONArray en List<Client>.
     */
    public List<Client> recupererListeImportee() throws IOException, JSONException {
        List<Client> liste = new ArrayList<>();
        JSONArray array = chargerTableau(fichierImporte);

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            Client client = JsonUtilitaire.JsonObjectToObjet(obj, Client.class);
            liste.add(client);
        }
        return liste;
    }

    /**
     * Vérifie si un client identique
     * existe déjà dans le tableau.
     * Puisque les champs sont
     * obligatoires dans le formulaire,
     * on compare directement les valeurs.
     *
     * @param tableau Le tableau JSON à parcourir.
     * @param nouveau Le client à comparer.
     * @return Vrai si tous les champs correspondent exactement (insensible à la casse).
     * @throws JSONException Si une erreur survient lors de la lecture du JSON.
     */
    private boolean contientClient(JSONArray tableau, Client nouveau) throws JSONException {
        boolean existe = false;
        int i = 0;

        while (i < tableau.length() && !existe) {
            JSONObject obj = tableau.getJSONObject(i);

            boolean match = nouveau.getNom().equalsIgnoreCase(obj.optString("nom_client", ""))
                         && nouveau.getAdresse().equalsIgnoreCase(obj.optString("adresse", ""))
                         && nouveau.getVille().equalsIgnoreCase(obj.optString("ville", ""))
                         && nouveau.getCodePostal().equalsIgnoreCase(obj.optString("code_postal", ""))
                         && nouveau.getTelephone().equalsIgnoreCase(obj.optString("telephone", ""))
                         && nouveau.getMail().equalsIgnoreCase(obj.optString("email", ""));

            if (match) {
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
            // Filtrage : On n'ajoute pas les clients qui sont déjà présents dans le fichier local
            // (basé sur l'identifiant 'id' qui correspond au 'socid' de Dolibarr)
            if (!estDejaEnLocal(client)) {
                tableau.put(JsonUtilitaire.ObjetToJsonObject(client));
            }
        }

        preferenceService.ecrireFichier(fichierImporte, tableau.toString(4));
    }

    /**
     * Vérifie si un client existe déjà dans le fichier local via son ID.
     *
     * @param client le client à vérifier
     * @return true si l'ID est trouvé dans le fichier local
     * @throws IOException erreur d'IO
     * @throws JSONException erreur JSON
     */
    private boolean estDejaEnLocal(Client client) throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        for (int i = 0; i < locaux.length(); i++) {
            JSONObject obj = locaux.getJSONObject(i);
            if (client.getId().equals(obj.optString("id", ""))) {
                return true;
            }
        }
        return false;
    }
}