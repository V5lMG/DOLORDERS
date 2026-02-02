/*
 * Pas de copyright ni de droit d'auteur      01/02/2025
 * ResumeCommandeService.java
 */
package fr.dolorders.modele.service;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.LigneCommande;

/**
 * Service gérant le résumé de la commande en cours.
 * Utilise des variables statiques pour garder les données en mémoire
 * lors de la navigation entre les pages.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ResumeCommandeService {

    private static Client clientEnCours;
    private static List<LigneCommande> lignesCommande = new ArrayList<>();

    public void setClient(Client client) {
        // On ne met à jour le client que s'il n'est pas null (pour éviter de l'écraser par erreur)
        if (client != null) {
            clientEnCours = client;
        }
    }

    public Client getClient() {
        return clientEnCours;
    }

    public List<LigneCommande> getLignesCommande() {
        return lignesCommande;
    }

    /**
     * Ajoute un article ou met à jour la quantité s'il existe déjà.
     */
    public void ajouterOuMettreAJourLigne(Article article, int quantite) {
        if (article == null || quantite <= 0) return;

        // Vérifie si l'article est déjà dans la liste
        for (LigneCommande ligne : lignesCommande) {
            if (ligne.getArticle().getId().equals(article.getId())) {
                // Si oui, on remplace la quantité (ou on additionne selon ton choix, ici on remplace)
                ligne.setQuantite(quantite);
                return;
            }
        }

        // Sinon on crée une nouvelle ligne
        lignesCommande.add(new LigneCommande(article, quantite));
    }

    public void supprimerLigne(int position) {
        if (position >= 0 && position < lignesCommande.size()) {
            lignesCommande.remove(position);
        }
    }

    public int getNombreArticlesTotal() {
        int total = 0;
        for (LigneCommande ligne : lignesCommande) {
            total += ligne.getQuantite();
        }
        return total;
    }

    public double getPrixTotalCommande() {
        double total = 0;
        for (LigneCommande ligne : lignesCommande) {
            total += ligne.getPrixTotalLigne();
        }
        return total;
    }
}