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
 * Service gérant le cycle de vie des commandes.
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeService {
    private static final String FICHIER_COMMANDES = "commandes_local.json";

    private final CommandeStockage stockage;
    private final PreferenceService preferenceService;

    /**
     * Initialise le service et la logique de stockage associée.
     *
     * @param context Contexte de l'application nécessaire pour l'accès aux fichiers.
     */
    public CommandeService(Context context) {
        this.stockage = new CommandeStockage(context, FICHIER_COMMANDES);
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Construit une commande complète à partir des éléments choisis par l'utilisateur
     * et demande sa sauvegarde.
     *
     * @param client le client associé à la commande (ne doit pas être null).
     * @param lignes la liste des articles commandés (ne doit pas être vide).
     * @param totalTTC le montant total calculé de la commande.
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
        commande.setIdCommandeErp(null);

        // Gestion de l'utilisateur (Nom Prénom)
        int idUser = preferenceService.getUtilisateurId();
        if (idUser > 0) {
            commande.setFkUserSaisie(String.valueOf(idUser));
        } else {
            commande.setFkUserSaisie("");
        }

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

    /**
     * Récupère la liste complète des commandes locales.
     */
    public List<Commande> recupererToutesLesCommandesLocales() {
        try {
            return stockage.recupererToutesLesCommandes();
        } catch (IOException | JSONException e) {
            return new ArrayList<>();
        }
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
     * Supprime une commande du stockage local.
     *
     * @param commande La commande à supprimer
     * @return true si la suppression a réussi, false sinon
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

    public boolean modifierCommandeLocal(Commande commande) {
        try {
            // Il faut s'assurer d'avoir une méthode modifier dans CommandeStockage
            // Si elle n'existe pas, on peut utiliser supprimer + ajouter (un peu brut mais fonctionnel)
            // Ou mieux, implémenter modifierDansLocal dans CommandeStockage
            stockage.modifierCommandeLocal(commande);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Filtre la liste des commandes selon le nom du client.
     */
    public List<Commande> filtrerCommandesParClient(List<Commande> source, String filtreNom) {
        if (filtreNom == null || filtreNom.trim().isEmpty()) {
            return new ArrayList<>(source);
        }

        List<Commande> resultats = new ArrayList<>();
        String filtre = filtreNom.toLowerCase().trim();

        for (Commande cmd : source) {
            if (cmd.getNomClient() != null && cmd.getNomClient().toLowerCase().contains(filtre)) {
                resultats.add(cmd);
            }
        }
        return resultats;
    }

    /**
     * Calcule la quantité totale d'articles dans une commande (somme des quantités des lignes).
     */
    public int calculerQuantiteTotale(Commande commande) {
        if (commande == null || commande.getLignes() == null) return 0;
        int total = 0;
        for (LigneCommande ligne : commande.getLignes()) {
            total += ligne.getQuantite();
        }
        return total;
    }
}
