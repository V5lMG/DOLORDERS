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
 * Service gérant la création, la modification, la suppression et la lecture
 * des commandes dans le stockage local de l'application.
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeService {

    /** Nom du fichier où sont stockées les commandes locales */
    private static final String FICHIER_COMMANDES = "commandes_local.json";

    /** Instance pour gérer l'accès physique au fichier des commandes */
    private final CommandeStockage stockage;

    /** Instance pour accéder aux préférences et aux fichiers internes */
    private final PreferenceService preferenceService;

    /**
     * Initialise le service et la logique de stockage associée.
     *
     * @param context Contexte de l'application pour l'accès aux fichiers.
     */
    public CommandeService(Context context) {
        this.stockage = new CommandeStockage(context, FICHIER_COMMANDES);
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Construit un objet Commande complet et demande sa sauvegarde locale.
     *
     * @param client Le client associé à la commande.
     * @param lignes La liste des articles commandés.
     * @param totalTTC Le montant total calculé de la commande.
     * @return True si la sauvegarde a réussi, false sinon.
     */
    public boolean sauvegarderNouvelleCommande(Client client, List<LigneCommande> lignes, double totalTTC) {
        boolean succes = false;

        if (client != null && lignes != null && !lignes.isEmpty()) {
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
     * Méthode privée pour construire l'objet Commande.
     * @param client Le client.
     * @param lignes Les lignes de la commande.
     * @param totalTTC Le total.
     * @return L'objet Commande prêt à être sauvegardé.
     */
    private Commande creerObjetCommande(Client client, List<LigneCommande> lignes, double totalTTC) {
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
     * Récupère la liste complète des commandes depuis le stockage local.
     * @return Une liste de commandes, ou une liste vide en cas d'erreur.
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
     * Récupère les commandes locales d'un client spécifique.
     *
     * @param idClient ID du client à filtrer
     * @return Liste des commandes trouvées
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
     * @param commande La commande à supprimer.
     * @return True si la suppression a réussi, false sinon.
     */
    public boolean supprimerCommande(Commande commande) {
        boolean succes;
        try {
            stockage.supprimerDansLocal(commande.getIdLocal());
            succes = true;
        } catch (Exception e) {
            succes = false;
        }
        return succes;
    }

    /**
     * Demande la modification d'une commande dans le stockage local.
     * @param commande La commande avec les nouvelles données.
     * @return True si la modification a réussi, false sinon.
     */
    public boolean modifierCommandeLocal(Commande commande) {
        boolean succes;
        try {
            // Il faut s'assurer d'avoir une méthode modifier dans CommandeStockage
            // Si elle n'existe pas, on peut utiliser supprimer + ajouter (un peu brut mais fonctionnel)
            // Ou mieux, implémenter modifierDansLocal dans CommandeStockage
            stockage.modifierCommandeLocal(commande);
            succes = true;
        } catch (Exception e) {
            e.printStackTrace();
            succes = false;
        }
        return succes;
    }

    /**
     * Filtre une liste de commandes pour ne garder que celles correspondant au nom du client.
     * @param source La liste complète des commandes.
     * @param filtreNom Le nom de client à rechercher.
     * @return Une nouvelle liste contenant les résultats filtrés.
     */
    public List<Commande> filtrerCommandesParClient(List<Commande> source, String filtreNom) {
        List<Commande> resultats;

        if (filtreNom == null || filtreNom.trim().isEmpty()) {
            resultats = new ArrayList<>(source);
        } else {
            resultats = new ArrayList<>();
            String filtre = filtreNom.toLowerCase().trim();
            for (Commande cmd : source) {
                if (cmd.getNomClient() != null && cmd.getNomClient().toLowerCase().contains(filtre)) {
                    resultats.add(cmd);
                }
            }
        }
        return resultats;
    }

    /**
     * Calcule la quantité totale d'articles pour une commande donnée.
     * @param commande La commande concernée.
     * @return Le nombre total d'articles.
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
