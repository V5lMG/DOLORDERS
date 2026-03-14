/*
 * Pas de copyright ni de droit d'auteur      05/02/2026
 * CommandeService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.modele.stockage.CommandeStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Service gerant la creation, la modification, la suppression et la lecture
 * des commandes dans le stockage local de l'application.
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeService {

    /** Nom du fichier ou sont stockees les commandes locales. */
    private static final String FICHIER_COMMANDES = "commandes_local.json";

    /** Instance pour gerer l'acces physique au fichier des commandes. */
    private final CommandeStockage stockage;

    /** Instance pour acceder aux preferences et aux fichiers internes. */
    private final PreferenceService preferenceService;

    /**
     * Initialise le service et la logique de stockage associee.
     *
     * @param context Contexte de l'application pour l'acces aux fichiers
     */
    public CommandeService(Context context) {
        this.stockage = new CommandeStockage(context, FICHIER_COMMANDES);
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Construit un objet Commande complet et demande sa sauvegarde locale.
     *
     * @param client Le client associe a la commande
     * @param lignes La liste des articles commandes
     * @param totalTTC Le montant total calcule de la commande
     * @return True si la sauvegarde a reussi, false sinon
     */
    public boolean sauvegarderNouvelleCommande(
            Client client,
            List<LigneCommande> lignes,
            double totalTTC) {

        boolean succes = false;
        boolean estValide = client != null && lignes != null
                && !lignes.isEmpty();

        if (estValide) {
            Commande commande = creerObjetCommande(client, lignes, totalTTC);
            try {
                stockage.ajouterCommandeLocal(commande);
                succes = true;
            } catch (IOException | JSONException e) {
                e.printStackTrace();
            }
        }

        return succes;
    }

    /**
     * Methode privee pour construire l'objet Commande.
     *
     * @param client Le client
     * @param lignes Les lignes de la commande
     * @param totalTTC Le total
     * @return L'objet Commande pret a etre sauvegarde
     */
    private Commande creerObjetCommande(
            Client client,
            List<LigneCommande> lignes,
            double totalTTC) {

        Commande commande = new Commande();
        commande.setIdClient(client.getId());
        commande.setNomClient(client.getNom());
        commande.setTotalTTC(totalTTC);
        commande.setDateCommande(DateUtilitaire.getMaintenantDate());
        commande.setIdCommandeErp(null);

        int idUser = preferenceService.getUtilisateurId();
        String fkUser = (idUser > 0) ? String.valueOf(idUser) : "";
        commande.setFkUserSaisie(fkUser);
        commande.setLignes(lignes);

        return commande;
    }

    /**
     * Recupere la liste complete des commandes depuis le stockage local.
     *
     * @return Une liste de commandes, ou une liste vide en cas d'erreur
     */
    public List<Commande> recupererToutesLesCommandesLocales() {
        List<Commande> liste;
        try {
            liste = stockage.recupererToutesLesCommandes();
        } catch (IOException | JSONException e) {
            liste = new ArrayList<>();
        }
        return liste;
    }

    /**
     * Recupere les commandes locales d'un client specifique.
     *
     * @param idClient ID du client a filtrer
     * @return Liste des commandes trouvees
     */
    public List<Commande> recupererCommandesParClient(String idClient) {
        List<Commande> toutes = recupererToutesLesCommandesLocales();
        List<Commande> filtrees = new ArrayList<>();

        for (Commande c : toutes) {
            if (idClient != null && idClient.equals(c.getIdClient())) {
                filtrees.add(c);
            }
        }

        return filtrees;
    }

    /**
     * Demande la suppression d'une commande du stockage local.
     *
     * @param commande La commande a supprimer
     * @return True si la suppression a reussi, false sinon
     */
    public boolean supprimerCommande(Commande commande) {
        boolean succes = false;
        try {
            stockage.supprimerDansLocal(commande.getIdLocal());
            succes = true;
        } catch (Exception e) {
            // L'exception est interceptee, succes reste a false
        }
        return succes;
    }

    /**
     * Demande la modification d'une commande dans le stockage local.
     *
     * @param commande La commande avec les nouvelles donnees
     * @return True si la modification a reussi, false sinon
     */
    public boolean modifierCommandeLocal(Commande commande) {
        boolean succes = false;
        try {
            stockage.modifierCommandeLocal(commande);
            succes = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return succes;
    }

    /**
     * Filtre une liste de commandes selon le nom du client.
     *
     * @param source La liste complete des commandes
     * @param filtreNom Le nom de client a rechercher
     * @return Une nouvelle liste contenant les resultats filtres
     */
    public List<Commande> filtrerCommandesParClient(
            List<Commande> source,
            String filtreNom) {

        List<Commande> resultats;

        if (filtreNom == null || filtreNom.trim().isEmpty()) {
            resultats = new ArrayList<>(source);
        } else {
            resultats = new ArrayList<>();
            String filtre = filtreNom.toLowerCase().trim();

            for (Commande cmd : source) {
                boolean aUnNom = cmd.getNomClient() != null;
                if (aUnNom) {
                    String nomBas = cmd.getNomClient().toLowerCase();
                    if (nomBas.contains(filtre)) {
                        resultats.add(cmd);
                    }
                }
            }
        }

        return resultats;
    }

    /**
     * Calcule la quantite totale d'articles pour une commande donnee.
     *
     * @param commande La commande concernee
     * @return Le nombre total d'articles
     */
    public int calculerQuantiteTotale(Commande commande) {
        int total = 0;
        if (commande != null && commande.getLignes() != null) {
            for (LigneCommande ligne : commande.getLignes()) {
                total += ligne.getQuantite();
            }
        }
        return total;
    }
}