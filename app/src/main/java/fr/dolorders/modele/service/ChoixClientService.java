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
 * Service gerant la recuperation, le filtrage et le tri des clients.
 * Manipule les donnees clients stockees localement en JSON.
 *
 * @author Rodrigo Xavier Taborda
 */
public class ChoixClientService {

    /** Nom du fichier JSON contenant les clients crees localement. */
    private static final String NOM_FICHIER_CLIENTS_LOCAL =
            "clients_local.json";

    /** Nom du fichier JSON contenant les clients importes de Dolibarr. */
    private static final String NOM_FICHIER_CLIENTS_IMPORTE =
            "clients_importe.json";

    /** Nombre maximum de clients affiches par page dans la liste. */
    private final int CLIENTS_PAR_PAGE = 7;

    /** Liste des clients correspondant aux criteres de recherche actuels. */
    private final List<Client> clientsFiltres;

    /** Objet utilise pour transformer le JSON en objets Java. */
    private final Gson gson;

    /** Service permettant de lire et ecrire dans les fichiers du telephone. */
    private final PreferenceService preferenceService;

    /** Indicateur vrai si aucun client n'existe dans les fichiers sources. */
    private boolean baseClientsVide = true;

    /**
     * Constructeur initialisant les services et la liste de travail.
     *
     * @param context Contexte Android pour l'acces au stockage
     */
    public ChoixClientService(Context context) {
        this.gson = new Gson();
        this.preferenceService = new PreferenceService(context);
        this.clientsFiltres = new ArrayList<>();
    }

    /**
     * Charge les clients depuis les fichiers et applique les filtres.
     *
     * @param filtres Criteres de recherche saisis par l'utilisateur
     */
    public void chargerEtFiltrerClients(FiltreRechercheClient filtres) {
        clientsFiltres.clear();
        baseClientsVide = true;

        traiterFichier(NOM_FICHIER_CLIENTS_LOCAL, clientsFiltres, filtres);
        traiterFichier(NOM_FICHIER_CLIENTS_IMPORTE, clientsFiltres, filtres);
    }

    /**
     * Extrait une portion de la liste filtree pour gerer l'affichage.
     *
     * @param page Numero de la page demandee
     * @return Sous-liste de clients pour la page specifiee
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
     * Calcule le nombre de pages totales necessaires pour la pagination.
     *
     * @return Nombre de pages (minimum 1)
     */
    public int getNombreTotalPages() {
        int pages = 1;
        if (!clientsFiltres.isEmpty()) {
            double total = clientsFiltres.size();
            pages = (int) Math.ceil(total / CLIENTS_PAR_PAGE);
        }
        return pages;
    }

    /**
     * Lit un fichier JSON et ajoute les clients valides a la liste.
     *
     * @param nomFichier Nom du fichier JSON a traiter
     * @param listeResultat Liste cible pour les clients trouves
     * @param filtres Criteres de recherche a appliquer
     */
    private void traiterFichier(
            String nomFichier,
            List<Client> listeResultat,
            FiltreRechercheClient filtres) {

        try {
            String jsonContenu = preferenceService.lireFichier(nomFichier);
            boolean estValide = jsonContenu != null
                    && !jsonContenu.isEmpty()
                    && !jsonContenu.equals("[]");

            if (estValide) {
                baseClientsVide = false;
                JSONArray array = JsonUtilitaire.ObjetToJsonArray(jsonContenu);
                parcourirEtFiltrerJson(array, listeResultat, filtres);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Transforme le JSON en objets Client et applique le filtre.
     *
     * @param array Tableau JSON source
     * @param liste Liste cible
     * @param filtres Criteres de recherche
     * @throws Exception En cas d'erreur de parsing JSON
     */
    private void parcourirEtFiltrerJson(
            JSONArray array,
            List<Client> liste,
            FiltreRechercheClient filtres) throws Exception {

        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            Client client = gson.fromJson(obj.toString(), Client.class);
            if (correspondAuxFiltres(client, filtres)) {
                liste.add(client);
            }
        }
    }

    /**
     * Indique si la base de donnees locale est totalement vide.
     *
     * @return True si aucun client n'a ete charge depuis les fichiers
     */
    public boolean estBaseClientsVide() {
        return baseClientsVide;
    }

    /**
     * Trie la liste des clients filtres selon un critere et un sens.
     *
     * @param critere Nom de la colonne (NOM, ADRESSE, VILLE)
     * @param ascendant True pour un tri A-Z, False pour Z-A
     */
    public void trierClients(String critere, boolean ascendant) {
        Comparator<Client> comp = null;

        if ("NOM".equals(critere)) {
            comp = (c1, c2) -> c1.getNom().compareToIgnoreCase(c2.getNom());
        } else if ("ADRESSE".equals(critere)) {
            comp = (c1, c2) -> c1.getAdresse()
                    .compareToIgnoreCase(c2.getAdresse());
        } else if ("VILLE".equals(critere)) {
            comp = (c1, c2) -> c1.getVille()
                    .compareToIgnoreCase(c2.getVille());
        }

        if (comp != null) {
            if (!ascendant) {
                comp = Collections.reverseOrder(comp);
            }
            clientsFiltres.sort(comp);
        }
    }

    /**
     * Verifie si un client remplit tous les criteres de recherche saisis.
     *
     * @param client Le client a tester
     * @param f L'objet contenant les filtres
     * @return True si le client correspond a la recherche
     */
    private boolean correspondAuxFiltres(
            Client client, FiltreRechercheClient f) {

        boolean match = true;

        if (estRenseigne(f.getId())) {
            String idClient = client.getId().toLowerCase();
            String idFiltre = f.getId().toLowerCase();
            if (!idClient.contains(idFiltre)) {
                match = false;
            }
        }

        if (match && estRenseigne(f.getNom())) {
            String nomClient = client.getNom().toLowerCase();
            String nomFiltre = f.getNom().toLowerCase();
            if (!nomClient.contains(nomFiltre)) {
                match = false;
            }
        }

        if (match && estRenseigne(f.getAdresse())) {
            String adrClient = client.getAdresse().toLowerCase();
            String adrFiltre = f.getAdresse().toLowerCase();
            if (!adrClient.contains(adrFiltre)) {
                match = false;
            }
        }

        if (match && estRenseigne(f.getCodePostal())) {
            if (!client.getCodePostal().contains(f.getCodePostal())) {
                match = false;
            }
        }

        if (match && estRenseigne(f.getVille())) {
            String villeClient = client.getVille().toLowerCase();
            String villeFiltre = f.getVille().toLowerCase();
            if (!villeClient.contains(villeFiltre)) {
                match = false;
            }
        }

        if (match && estRenseigne(f.getTelephone())) {
            if (!client.getTelephone().contains(f.getTelephone())) {
                match = false;
            }
        }

        return match;
    }

    /**
     * Verifie si une chaine de caracteres contient du texte valide.
     *
     * @param s La chaine a tester
     * @return True si la chaine n'est ni nulle ni vide
     */
    private boolean estRenseigne(String s) {
        return s != null && !s.trim().isEmpty();
    }
}