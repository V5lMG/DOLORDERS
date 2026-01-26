/*
 * Pas de copyright ni de droit d'auteur
 * ChoixClientService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;

import com.google.gson.Gson;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.utilitaire.FichierUtilitaire;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Service gérant la récupération et le filtrage des clients.
 * @author Xavier Taborda Rodrigo
 */
public class ChoixClientService {

    private static final String NOM_FICHIER_CLIENTS_LOCAL = "clients_local.json";

    // private static final String NOM_FICHIER_CLIENTS_IMPORTE = "clients.json";

    private final Context context;
    private final Gson gson;

    public ChoixClientService(Context context) {
        this.context = context;
        this.gson = new Gson();
    }

    /**
     * Lit les fichiers JSON, convertit en objets Client et applique les filtres.
     */
    public List<Client> chargerClientsFiltres(String fId, String fNom, String fAdresse,
                                              String fCp, String fVille, String fTel) {
        List<Client> resultats = new ArrayList<>();

        try {
            // Lecture fichier local
            String jsonLocal = FichierUtilitaire.lireFichier(context, NOM_FICHIER_CLIENTS_LOCAL);
            JSONArray arrayLocal = JsonUtilitaire.ObjetToJsonArray(jsonLocal);

            for (int i = 0; i < arrayLocal.length(); i++) {
                JSONObject obj = arrayLocal.getJSONObject(i);
                Client client = gson.fromJson(obj.toString(), Client.class);

                if (correspondAuxFiltres(client, fId, fNom, fAdresse, fCp, fVille, fTel)) {
                    resultats.add(client);
                }
            }

            // TODO : Ajouter ici la lecture du fichier contenant les clients
            //  importé de Dolibarr quand il existera

        } catch (Exception e) {
            e.printStackTrace();
        }

        return resultats;
    }

    /**
     * Vérifie si un client correspond aux critères (Logique métier).
     */
    private boolean correspondAuxFiltres(Client client, String fId, String fNom, String fAdresse,
                                         String fCp, String fVille, String fTel) {
        if (!estVide(fId) && !client.getId().toLowerCase().contains(fId.toLowerCase())) return false;
        if (!estVide(fNom) && !client.getNom().toLowerCase().contains(fNom.toLowerCase())) return false;
        if (!estVide(fAdresse) && !client.getAdresse().toLowerCase().contains(fAdresse.toLowerCase())) return false;
        if (!estVide(fCp) && !client.getCodePostal().contains(fCp)) return false;
        if (!estVide(fVille) && !client.getVille().toLowerCase().contains(fVille.toLowerCase())) return false;
        if (!estVide(fTel) && !client.getTelephone().contains(fTel)) return false;

        return true;
    }

    private boolean estVide(String s) {
        return s == null || s.trim().isEmpty();
    }
}