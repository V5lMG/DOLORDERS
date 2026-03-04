/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * MenuNavigationService.java
 */
package fr.dolorders.modele.service;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import fr.dolorders.R;
import fr.dolorders.controleur.AccueilActivite;
import fr.dolorders.controleur.ClientActivite;
import fr.dolorders.controleur.CreerClientActivite;
import fr.dolorders.controleur.CommandeActivite;
import fr.dolorders.controleur.RechercheClientActivite;

/**
 * Service de navigation via DrawerLayout.
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 */
public class MenuNavigationService {

    /**
     * Classe interne contenant les informations de navigation.
     * Structure pour lier une activité et son nom.
     */
    private static class NavigationCible {
        final Class<?> destination;
        final int nomResId;

        NavigationCible(Class<?> destination, int nomResId) {
            this.destination = destination;
            this.nomResId = nomResId;
        }
    }

    /**
     * Ouvre le tiroir de navigation.
     *
     * @param tiroir Layout du menu
     */
    public void ouvrirTiroir(DrawerLayout tiroir) {
        if (tiroir != null) {
            tiroir.openDrawer(GravityCompat.START);
        }
    }

    /**
     * Ferme le tiroir de navigation.
     *
     * @param tiroir Layout du menu
     */
    public void fermerTiroir(DrawerLayout tiroir) {
        if (tiroir != null) {
            tiroir.closeDrawer(GravityCompat.START);
        }
    }

    /**
     * Gère un clic sur un item de navigation.
     *
     * @param activite activité courante
     * @param tiroir tiroir de navigation
     * @param itemId id de l'item sélectionné
     * @return true si l'événement est traité
     */
    public boolean gererNavigation(Activity activite,
                                   DrawerLayout tiroir,
                                   int itemId) {
        boolean traite = true;
        fermerTiroir(tiroir);

        if (itemId == R.id.nav_creer_client) {
            executerActionCreerClient(activite);

        } else if (itemId == R.id.nav_synchro_donnees || itemId == R.id.nav_envoi_donnees) {
            executerActionTransfert(activite, itemId);

        } else {
            NavigationCible cible = getCibleNavigation(itemId);
            if (cible != null) {
                lancerActivite(activite, cible.destination, cible.nomResId);
            } else {
                traite = false;
            }
        }

        return traite;
    }

    /**
     * Associe un ID de menu à une destination.
     * @param itemId Id de l'item
     * @return Données de navigation ou null
     */
    private NavigationCible getCibleNavigation(int itemId) {
        NavigationCible cible = null;

        if (itemId == R.id.accueil) {
            cible = new NavigationCible(AccueilActivite.class,
                                   R.string.nav_accueil);

        } else if (itemId == R.id.nav_clients) {
            cible = new NavigationCible(ClientActivite.class,
                                   R.string.nav_clients_affichage);

        } else if (itemId == R.id.nav_commandes) {
            cible = new NavigationCible(CommandeActivite.class,
                                   R.string.nav_commandes_affichage);

        } else if (itemId == R.id.nav_creer_commande) {
            cible = new NavigationCible(RechercheClientActivite.class,
                                   R.string.nav_commandes_creation);
        }

        return cible;
    }

    /**
     * Démarre l'activité si elle n'est pas déjà affichée.
     *
     * @param activite Context actuel
     * @param destination Classe cible
     * @param nomPageResId Ressource pour le label du Toast
     */
    private void lancerActivite(Activity activite,
                                Class<?> destination,
                                int nomPageResId) {
        if (activite.getClass().equals(destination)) {
            String nomPage = activite.getString(nomPageResId);
            String msg = activite.getString(R.string.msg_deja_sur_page, nomPage);
            Toast.makeText(activite, msg, Toast.LENGTH_SHORT).show();
        } else {
            activite.startActivity(new Intent(activite, destination));
        }
    }

    /**
     * Appelle la méthode de création selon l'activité.
     *
     * @param activite Context actuel
     */
    private void executerActionCreerClient(Activity activite) {
        if (activite instanceof AccueilActivite) {
            ((AccueilActivite) activite).onClickCreerClient(null);
        } else if (activite instanceof ClientActivite) {
            ((ClientActivite) activite).onClickAjouterClient(null);
        } else {
            Intent intent = new Intent(activite,
                                       CreerClientActivite.class);
            activite.startActivity(intent);
        }
    }

    /**
     * Gère l'envoi ou la synchronisation des données.
     *
     * @param activite Context actuel
     * @param itemId Id de l'action
     */
    private void executerActionTransfert(Activity activite, int itemId) {
        boolean estSync = (itemId == R.id.nav_synchro_donnees);
        String cle = estSync ? "LANCER_SYNC" : "ACTION_ENVOI";

        if (activite instanceof AccueilActivite) {
            AccueilActivite accueil = (AccueilActivite) activite;
            if (estSync) {
                accueil.lancerMultiSynchronisationDepuisMenu();
            } else {
                accueil.onClickEnvoyerDonnees(null);
            }
        } else {
            Intent intent = new Intent(activite, AccueilActivite.class);
            intent.putExtra(cle, true);
            activite.startActivity(intent);
        }
    }
}
