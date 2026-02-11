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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.FiltreRechercheClient;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Service gérant la récupération et le filtrage des clients.
 * @author Xavier Taborda Rodrigo
 */
public class ChoixClientService {

    private static final String NOM_FICHIER_CLIENTS_LOCAL = "clients_local.json";

    private static final String NOM_FICHIER_CLIENTS_IMPORTE = "clients_importe.json";

    private final int CLIENTS_PAR_PAGE = 7;
    private List<Client> clientsFiltres;

    private final Gson gson;
    private final PreferenceService preferenceService;

    private boolean baseClientsVide = true;

    public ChoixClientService(Context context) {
        this.gson = new Gson();
        this.preferenceService = new PreferenceService(context);
        this.clientsFiltres = new ArrayList<>();
    }

    /**
     * Lit les fichiers JSON, convertit en objets Client et applique les filtres.
     */
    public void chargerEtFiltrerClients(String fId, String fNom, String fAdresse,
                                        String fCp, String fVille, String fTel) {
        clientsFiltres.clear();
        baseClientsVide = true;

        FiltreRechercheClient filtres = new FiltreRechercheClient(fId, fNom, fAdresse, fCp, fVille, fTel);

        // Traitement du fichier contenant les clients non synchro
        traiterFichier(NOM_FICHIER_CLIENTS_LOCAL, clientsFiltres, filtres);

        // Traitement du fichier contenant les clients importes depuis Dolibarr
        traiterFichier(NOM_FICHIER_CLIENTS_IMPORTE, clientsFiltres, filtres);
    }

    /**
     * Retourne la sous-liste de clients pour une page donnée.
     * (Basé sur la liste clientsFiltres).
     */
    public List<Client> getClientsPourPage(int page) {
        List<Client> pageClients = new ArrayList<>();
        int debut = page * CLIENTS_PAR_PAGE;
        int fin = Math.min(debut + CLIENTS_PAR_PAGE, clientsFiltres.size());

        if (debut < clientsFiltres.size()) {
            for (int i = debut; i < fin; i++) {
                pageClients.add(clientsFiltres.get(i));
            }
        }
        return pageClients;
    }

    /**
     * Calcule le nombre total de pages.
     */
    public int getNombreTotalPages() {
        if (clientsFiltres.isEmpty()){
            return 1;
        }
        return (int) Math.ceil((double) clientsFiltres.size() / CLIENTS_PAR_PAGE);
    }

    /**
     * Méthode utilitaire pour lire un fichier JSON et filtrer les résultats.
     *
     * @param nomFichier le nom du fichier à lire.
     * @param listeResultat la liste où ajouter les clients trouvés.
     * @param filtres l'objet contenant les critères de recherche.
     */
    private void traiterFichier(String nomFichier, List<Client> listeResultat, FiltreRechercheClient filtres) {
        try {
            String jsonContenu = preferenceService.lireFichier(nomFichier);

            // Si on trouve des données, la base n'est pas vide
            if (jsonContenu != null && !jsonContenu.isEmpty() && !jsonContenu.equals("[]")) {
                baseClientsVide = false;

                JSONArray jsonArray = JsonUtilitaire.ObjetToJsonArray(jsonContenu);

                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    Client client = gson.fromJson(obj.toString(), Client.class);

                    if (correspondAuxFiltres(client, filtres)) {
                        listeResultat.add(client);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Indique si aucun client n'existe dans les fichiers (avant filtres).
     */
    public boolean estBaseClientsVide() {
        return baseClientsVide;
    }

    /**
     * Trie une liste de clients selon un critère donné.
     * @param critere "NOM", "ADRESSE" ou "VILLE".
     * @param ascendant true pour A-Z, false pour Z-A.
     */
    public void trierClients(String critere, boolean ascendant) {
        Comparator<Client> comparator = null;

        switch (critere) {
            case "NOM":
                comparator = (c1, c2) -> c1.getNom().compareToIgnoreCase(c2.getNom());
                break;
            case "ADRESSE":
                comparator = (c1, c2) -> c1.getAdresse().compareToIgnoreCase(c2.getAdresse());
                break;
            case "VILLE":
                comparator = (c1, c2) -> c1.getVille().compareToIgnoreCase(c2.getVille());
                break;
        }

        if (comparator != null) {
            if (!ascendant) {
                comparator = Collections.reverseOrder(comparator);
            }
            Collections.sort(clientsFiltres, comparator);
        }
    }

    /**
     * Vérifie si un client correspond aux critères.
     */
    private boolean correspondAuxFiltres(Client client, FiltreRechercheClient f) {
        boolean estValide = true;

        if (estValide && !estVide(f.getId())) {
            if (!client.getId().toLowerCase().contains(f.getId().toLowerCase())) {
                estValide = false;
            }
        }

        if (estValide && !estVide(f.getNom())) {
            if (!client.getNom().toLowerCase().contains(f.getNom().toLowerCase())) {
                estValide = false;
            }
        }

        if (estValide && !estVide(f.getAdresse())) {
            if (!client.getAdresse().toLowerCase().contains(f.getAdresse().toLowerCase())) {
                estValide = false;
            }
        }

        if (estValide && !estVide(f.getCodePostal())) {
            if (!client.getCodePostal().contains(f.getCodePostal())) {
                estValide = false;
            }
        }

        if (estValide && !estVide(f.getVille())) {
            if (!client.getVille().toLowerCase().contains(f.getVille().toLowerCase())) {
                estValide = false;
            }
        }

        if (estValide && !estVide(f.getTelephone())) {
            if (!client.getTelephone().contains(f.getTelephone())) {
                estValide = false;
            }
        }
        return estValide;
    }

    private boolean estVide(String s) {
        return s == null || s.trim().isEmpty();
    }
}