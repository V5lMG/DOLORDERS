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
 * Service gérant la récupération, le filtrage et le tri des clients.
 * Permet de manipuler les données clients stockées localement en JSON.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ChoixClientService {

    /** Nom du fichier JSON contenant les clients créés localement */
    private static final String NOM_FICHIER_CLIENTS_LOCAL = "clients_local.json";

    /** Nom du fichier JSON contenant les clients importés de Dolibarr */
    private static final String NOM_FICHIER_CLIENTS_IMPORTE = "clients_importe.json";

    /** Nombre maximum de clients affichés par page dans la liste */
    private final int CLIENTS_PAR_PAGE = 7;

    /** Liste des clients correspondant aux critères de recherche actuels */
    private List<Client> clientsFiltres;

    /** Objet utilisé pour transformer le JSON en objets Java */
    private final Gson gson;

    /** Service permettant de lire et écrire dans les fichiers du téléphone */
    private final PreferenceService preferenceService;

    /** Indicateur vrai si aucun client n'existe dans les fichiers sources */
    private boolean baseClientsVide = true;

    /**
     * Constructeur initialisant les services et la liste de travail.
     * @param context Contexte Android pour l'accès au stockage.
     */
    public ChoixClientService(Context context) {
        this.gson = new Gson();
        this.preferenceService = new PreferenceService(context);
        this.clientsFiltres = new ArrayList<>();
    }

    /**
     * Charge les clients depuis les fichiers JSON et applique les filtres de recherche.
     * @param filtres Objet contenant les critères de saisie de l'utilisateur.
     */
    public void chargerEtFiltrerClients(FiltreRechercheClient filtres) {
        clientsFiltres.clear();
        baseClientsVide = true;

        traiterFichier(NOM_FICHIER_CLIENTS_LOCAL, clientsFiltres, filtres);
        traiterFichier(NOM_FICHIER_CLIENTS_IMPORTE, clientsFiltres, filtres);
    }

    /**
     * Extrait une portion de la liste filtrée pour gérer l'affichage par page.
     * @param page Numéro de la page demandée.
     * @return Sous-liste de clients pour la page spécifiée.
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
     * Calcule le nombre de pages totales nécessaires pour la pagination.
     * @return Nombre de pages (minimum 1).
     */
    public int getNombreTotalPages() {
        int pages = 1;
        if (!clientsFiltres.isEmpty()){
            pages = (int) Math.ceil((double) clientsFiltres.size() / CLIENTS_PAR_PAGE);
        }
        return pages;
    }

    /**
     * Lit un fichier JSON et ajoute les clients valides à la liste de résultats.
     * @param nomFichier Nom du fichier JSON à traiter.
     * @param listeResultat Liste cible pour les clients trouvés.
     * @param filtres Critères de recherche à appliquer.
     */
    private void traiterFichier(String nomFichier, List<Client> listeResultat, FiltreRechercheClient filtres) {
        try {
            String jsonContenu = preferenceService.lireFichier(nomFichier);
            if (jsonContenu != null && !jsonContenu.isEmpty() && !jsonContenu.equals("[]")) {
                baseClientsVide = false;
                JSONArray jsonArray = JsonUtilitaire.ObjetToJsonArray(jsonContenu);
                parcourirEtFiltrerJson(jsonArray, listeResultat, filtres);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Transforme chaque élément d'un tableau JSON en objet Client et le filtre.
     * @param array Tableau JSON source.
     * @param liste Liste cible.
     * @param filtres Critères de recherche.
     * @throws Exception En cas d'erreur de parsing JSON.
     */
    private void parcourirEtFiltrerJson(JSONArray array, List<Client> liste, FiltreRechercheClient filtres) throws Exception {
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            Client client = gson.fromJson(obj.toString(), Client.class);
            if (correspondAuxFiltres(client, filtres)) {
                liste.add(client);
            }
        }
    }

    /**
     * Indique si la base de données locale est totalement vide.
     * @return True si aucun client n'a été chargé depuis les fichiers.
     */
    public boolean estBaseClientsVide() {
        return baseClientsVide;
    }

    /**
     * Trie la liste des clients filtrés selon un critère et un sens donnés.
     * @param critere Nom de la colonne (NOM, ADRESSE, VILLE).
     * @param ascendant True pour un tri A-Z, False pour Z-A.
     */
    public void trierClients(String critere, boolean ascendant) {
        Comparator<Client> comp = null;

        if (critere.equals("NOM")) {
            comp = (c1, c2) -> c1.getNom().compareToIgnoreCase(c2.getNom());
        } else if (critere.equals("ADRESSE")) {
            comp = (c1, c2) -> c1.getAdresse().compareToIgnoreCase(c2.getAdresse());
        } else if (critere.equals("VILLE")) {
            comp = (c1, c2) -> c1.getVille().compareToIgnoreCase(c2.getVille());
        }

        if (comp != null) {
            if (!ascendant) {
                comp = Collections.reverseOrder(comp);
            }
            Collections.sort(clientsFiltres, comp);
        }
    }

    /**
     * Vérifie si un client remplit tous les critères de recherche saisis.
     * @param client Le client à tester.
     * @param f L'objet contenant les filtres.
     * @return True si le client correspond à la recherche.
     */
    private boolean correspondAuxFiltres(Client client, FiltreRechercheClient f) {
        boolean match = true;
        if (!estVide(f.getId()) && !client.getId().toLowerCase().contains(f.getId().toLowerCase())) match = false;
        if (match && !estVide(f.getNom()) && !client.getNom().toLowerCase().contains(f.getNom().toLowerCase())) match = false;
        if (match && !estVide(f.getAdresse()) && !client.getAdresse().toLowerCase().contains(f.getAdresse().toLowerCase())) match = false;
        if (match && !estVide(f.getCodePostal()) && !client.getCodePostal().contains(f.getCodePostal())) match = false;
        if (match && !estVide(f.getVille()) && !client.getVille().toLowerCase().contains(f.getVille().toLowerCase())) match = false;
        if (match && !estVide(f.getTelephone()) && !client.getTelephone().contains(f.getTelephone())) match = false;
        return match;
    }

    /**
     * Vérifie si une chaîne de caractères est vide ou nulle.
     * @param s La chaîne à tester.
     * @return True si la chaîne est vide.
     */
    private boolean estVide(String s) {
        return s == null || s.trim().isEmpty();
    }
}
