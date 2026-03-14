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

    /** Objet client sélectionné pour la commande actuelle */
    private static Client clientEnCours;

    /** Liste des lignes (articles, quantités, remises) de la commande */
    private static final List<LigneCommande> lignesCommande = new ArrayList<>();

    /**
     * Réinitialise la commande en cours (client et articles).
     * Doit être appelé avant de démarrer une nouvelle saisie.
     */
    public static void reinitialiserCommande() {
        clientEnCours = null;
        lignesCommande.clear();
    }

    /**
     * Définit le client associé à la commande en cours.
     * @param client Le client choisi par l'utilisateur.
     */
    public void setClient(Client client) {
        if (client != null) {
            clientEnCours = client;
        }
    }

    /**
     * Retourne le client de la commande actuelle.
     * @return L'objet Client.
     */
    public Client getClient() {
        return clientEnCours;
    }

    /**
     * Retourne la liste complète des articles ajoutés.
     * @return Une liste d'objets LigneCommande.
     */
    public List<LigneCommande> getLignesCommande() {
        return lignesCommande;
    }

    /**
     * Verifie si un article est deja present dans la commande.
     * Se base sur l'ID unique de l'article.
     * @param article L'article a rechercher.
     * @return True si l'article est deja dans la liste.
     */
    public boolean estArticleDejaPresent(Article article) {
        boolean present = false;

        if (article != null) {
            int i = 0;
            // la boucle s'arrete des que "present" passe a true
            while (i < lignesCommande.size() && !present) {
                LigneCommande ligne = lignesCommande.get(i);

                if (ligne.getArticle().getId().equals(article.getId())) {
                    present = true;
                }
                i++;
            }
        }

        return present;
    }

    /**
     * Ajoute une quantité à une ligne existante (Cumul).
     * @param article L'article concerné.
     * @param quantiteAjout Nombre d'unités à ajouter.
     * @param nouvelleRemise Nouveau pourcentage de remise.
     * @param tmsSaisie Date de modification.
     */
    public void cumulerQuantite(Article article, int quantiteAjout,
                                int nouvelleRemise, String tmsSaisie) {
        boolean trouve = false;
        int i = 0;
        while (i < lignesCommande.size() && !trouve) {
            LigneCommande ligne = lignesCommande.get(i);
            if (ligne.getArticle().getId().equals(article.getId())) {
                ligne.setQuantite(ligne.getQuantite() + quantiteAjout);
                ligne.setPourcentageRemise(nouvelleRemise);
                ligne.setTmsSaisie(tmsSaisie);
                trouve = true;
            }
            i++;
        }
    }

    /**
     * Ajoute un article ou met à jour sa quantité s'il existe déjà.
     * @param article L'article à ajouter ou modifier.
     * @param quantite La quantité finale souhaitée.
     * @param remise Le pourcentage de remise.
     * @param tmsSaisie Date de l'opération.
     */
    public void ajouterOuRemplacerLigne(Article article, int quantite,
                                        int remise, String tmsSaisie) {
        if (article != null && quantite > 0) {
            boolean misAJour = false;
            int i = 0;
            while (i < lignesCommande.size() && !misAJour) {
                LigneCommande ligne = lignesCommande.get(i);
                if (ligne.getArticle().getId().equals(article.getId())) {
                    ligne.setQuantite(quantite);
                    ligne.setPourcentageRemise(remise);
                    ligne.setTmsSaisie(tmsSaisie);
                    misAJour = true;
                }
                i++;
            }

            if (!misAJour) {
                LigneCommande nouvelleLigne = new LigneCommande(article, quantite, remise);
                nouvelleLigne.setTmsSaisie(tmsSaisie);
                lignesCommande.add(nouvelleLigne);
            }
        }
    }

    /**
     * Supprime une ligne de la commande en fonction de sa position.
     * @param position Index de la ligne dans la liste.
     */
    public void supprimerLigne(int position) {
        if (position >= 0 && position < lignesCommande.size()) {
            lignesCommande.remove(position);
        }
    }

    /**
     * Calcule le nombre total d'articles commandés.
     * @return Somme des quantités de toutes les lignes.
     */
    public int getNombreArticlesTotal() {
        int total = 0;
        for (LigneCommande ligne : lignesCommande) {
            total += ligne.getQuantite();
        }
        return total;
    }

    /**
     * Calcule le montant total TTC de la commande.
     * @return Somme des prix totaux de chaque ligne.
     */
    public double getPrixTotalCommande() {
        double total = 0;
        for (LigneCommande ligne : lignesCommande) {
            total += ligne.getPrixTotalLigne();
        }
        return total;
    }
}
