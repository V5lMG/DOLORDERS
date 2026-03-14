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
 * Gère la lecture, l'ajout, la modification et la détection de doublons.
 *
 * @author Valentin Munier-Génie
 */
public class ClientStockage {

    private final PreferenceService preferenceService;
    private final String fichierLocal;
    private final String fichierImporte;

    /**
     * Construit le service de stockage.
     *
     * @param ctx Contexte Android
     * @param loc Nom du fichier local
     * @param imp Nom du fichier importe
     */
    public ClientStockage(Context ctx, String loc, String imp) {
        this.preferenceService = new PreferenceService(ctx);
        this.fichierLocal = loc;
        this.fichierImporte = imp;
    }

    /**
     * Verifie si un client est deja present (Nom et Mail).
     *
     * @param client Client a verifier
     * @return True si present en local ou importe
     * @throws IOException Erreur de lecture
     * @throws JSONException Erreur de parsing
     */
    public boolean clientExisteDeja(Client client)
            throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        JSONArray importes = chargerTableau(fichierImporte);

        boolean presentLocal = contientClient(locaux, client);
        boolean presentImporte = contientClient(importes, client);

        return presentLocal || presentImporte;
    }

    /**
     * Ajoute un client dans le fichier local.
     *
     * @param client Client a ajouter
     * @throws IOException Erreur d'ecriture
     * @throws JSONException Erreur JSON
     */
    public void ajouterDansLocal(Client client)
            throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        locaux.put(JsonUtilitaire.ObjetToJsonObject(client));
        preferenceService.ecrireFichier(fichierLocal, locaux.toString(4));
    }

    /**
     * Supprime un client du fichier local via son ID.
     * * @param idClient Identifiant du client
     * @throws IOException Erreur d'ecriture
     * @throws JSONException Erreur JSON
     */
    public void supprimerDansLocal(String idClient)
            throws IOException, JSONException {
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
     *
     * @param modifie Client avec nouvelles infos
     * @throws IOException Erreur d'ecriture
     * @throws JSONException Erreur JSON
     */
    public void modifierDansLocal(Client modifie)
            throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        JSONArray nouveau = new JSONArray();
        String idCible = modifie.getId();
        boolean trouve = false;

        for (int i = 0; i < locaux.length(); i++) {
            JSONObject json = locaux.getJSONObject(i);
            if (idCible.equals(json.optString("id", ""))) {
                nouveau.put(JsonUtilitaire.ObjetToJsonObject(modifie));
                trouve = true;
            } else {
                nouveau.put(json);
            }
        }
        if (!trouve) {
            nouveau.put(JsonUtilitaire.ObjetToJsonObject(modifie));
        }
        preferenceService.ecrireFichier(fichierLocal, nouveau.toString(4));
    }

    /**
     * Charge un fichier et le convertit en JSONArray.
     *
     * @param nom Nom du fichier
     * @return JSONArray genere
     */
    private JSONArray chargerTableau(String nom)
            throws IOException, JSONException {
        String contenu = preferenceService.lireFichier(nom);
        JSONArray resultat;

        if (contenu == null || contenu.trim().isEmpty()) {
            resultat = new JSONArray();
        } else {
            resultat = JsonUtilitaire.ObjetToJsonArray(contenu);
        }

        return resultat;
    }

    /**
     * Lit le fichier local et convertit en liste d'objets.
     *
     * @return Liste de clients locaux
     */
    public List<Client> recupererListeComplete()
            throws IOException, JSONException {
        List<Client> liste = new ArrayList<>();
        JSONArray array = chargerTableau(fichierLocal);

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            liste.add(JsonUtilitaire.JsonObjectToObjet(obj, Client.class));
        }
        return liste;
    }

    /**
     * Lit le fichier des clients importes.
     *
     * @return Liste de clients importes
     */
    public List<Client> recupererListeImportee()
            throws IOException, JSONException {
        List<Client> liste = new ArrayList<>();
        JSONArray array = chargerTableau(fichierImporte);

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            liste.add(JsonUtilitaire.JsonObjectToObjet(obj, Client.class));
        }
        return liste;
    }

    /**
     * Verifie si un client identique existe deja dans le tableau.
     *
     * @param tab Tableau JSON
     * @param n Client a comparer
     * @return True si correspondance exacte trouvee
     */
    private boolean contientClient(JSONArray tab, Client n)
            throws JSONException {
        boolean existe = false;
        int i = 0;

        while (i < tab.length() && !existe) {
            JSONObject o = tab.getJSONObject(i);
            boolean bool = n.getNom().equalsIgnoreCase(o.optString("nom_client", ""))
                         && n.getAdresse().equalsIgnoreCase(o.optString("adresse", ""))
                         && n.getVille().equalsIgnoreCase(o.optString("ville", ""))
                         && n.getCodePostal().equalsIgnoreCase(o.optString("cp", ""))
                         && n.getTelephone().equalsIgnoreCase(o.optString("tel", ""))
                         && n.getMail().equalsIgnoreCase(o.optString("email", ""));

            if (bool) {
                existe = true;
            }
            i++;
        }
        return existe;
    }

    /**
     * Met a jour le cache des clients importes depuis Dolibarr.
     *
     * @param clients Liste des clients telecharges
     */
    public void sauvegarderClientsImportes(List<Client> clients)
            throws IOException, JSONException {
        JSONArray tableau = new JSONArray();

        for (Client client : clients) {
            if (!estDejaEnLocal(client)) {
                tableau.put(JsonUtilitaire.ObjetToJsonObject(client));
            }
        }
        preferenceService.ecrireFichier(fichierImporte, tableau.toString(4));
    }

    /**
     * Verifie si l'ID d'un client est deja present dans le fichier local.
     *
     * @param client Client a verifier
     * @return True si l'ID est trouve
     */
    private boolean estDejaEnLocal(Client client)
            throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        boolean trouve = false;
        int i = 0;

        while (i < locaux.length() && !trouve) {
            JSONObject obj = locaux.getJSONObject(i);
            if (client.getId().equals(obj.optString("id", ""))) {
                trouve = true;
            }
            i++;
        }
        return trouve;
    }
}