/*
 * Pas de copyright ni de droit d'auteur      05/02/2026
 * CommandeService.java
 */

package fr.dolorders.modele.service;

import android.content.Context;

import org.json.JSONException;

import java.io.IOException;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.modele.stockage.CommandeStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Service gérant le cycle de vie des commandes.
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeService {
    private static final String FICHIER_COMMANDES = "commandes_local.json";

    private final CommandeStockage stockage;
    private final HeaderUiService headerService;

    /**
     * Initialise le service et la logique de stockage associée.
     *
     * @param context Contexte de l'application nécessaire pour l'accès aux fichiers.
     */
    public CommandeService(Context context) {
        this.stockage = new CommandeStockage(context, FICHIER_COMMANDES);
        this.headerService = new HeaderUiService(context);
    }

    /**
     * Construit une commande complète à partir des éléments choisis par l'utilisateur
     * et demande sa sauvegarde.
     *
     * @param client   Le client associé à la commande (ne doit pas être null).
     * @param lignes   La liste des articles commandés (ne doit pas être vide).
     * @param totalTTC Le montant total calculé de la commande.
     * @return true si la sauvegarde a réussi, false en cas de données invalides ou d'erreur technique.
     */
    public boolean sauvegarderNouvelleCommande(Client client, List<LigneCommande> lignes, double totalTTC) {
        if (client == null || lignes == null || lignes.isEmpty()) {
            return false;
        }

        Commande commande = new Commande();
        String dateActuelle = DateUtilitaire.getMaintenantDate();

        commande.setIdClient(client.getId()); // socid
        commande.setNomClient(client.getNom());
        commande.setTotalTTC(totalTTC);
        commande.setDateCommande(dateActuelle); // Date avec heure
        commande.setMajEffectue(0);
        commande.setIdCommandeErp(null);

        // Gestion de l'utilisateur (Nom Prénom)
        String nomUtilisateur = headerService.buildNomUtilisateur();
        if (nomUtilisateur == null || nomUtilisateur.isEmpty()) {
            nomUtilisateur = "Utilisateur Inconnu";
        }
        commande.setUserSaisie(nomUtilisateur);

        // Gestion des lignes
        commande.setLignes(lignes);

        try {
            stockage.ajouterCommandeLocal(commande);
            return true;
        } catch (IOException | JSONException e) {
            e.printStackTrace();
            return false;
        }
    }
}
