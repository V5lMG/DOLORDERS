/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * MenuNavigationService.java
 */
package fr.dolorders.modele.service;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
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
     * Ouvre le tiroir de navigation.
     *
     * @param tiroir DrawerLayout
     */
    public void ouvrirTiroir(DrawerLayout tiroir) {
        if (tiroir != null) {
            tiroir.openDrawer(GravityCompat.START);
        }
    }

    /**
     * Ferme le tiroir de navigation.
     *
     * @param tiroir DrawerLayout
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
    public boolean gererNavigation(Activity activite, DrawerLayout tiroir, int itemId) {
        Class<?> targetActivity = null;
        String messageToast = null;
        String pageName = "";

        if (itemId == R.id.accueil) {
            targetActivity = AccueilActivite.class;
            pageName = "Accueil";
        }
        else if (itemId == R.id.nav_clients) {
            targetActivity = ClientActivite.class;
            pageName = "Affichage des clients";
        }
        else if (itemId == R.id.nav_commandes) {
            targetActivity = CommandeActivite.class;
            pageName = "Affichage des commandes non envoyées";
        }
        else if (itemId == R.id.nav_creer_client) {
            if (activite instanceof AccueilActivite || activite instanceof ClientActivite) {
                fermerTiroir(tiroir);
                if (activite instanceof AccueilActivite) {
                    ((AccueilActivite) activite).onClickCreerClient(null);
                } else if (activite instanceof ClientActivite) {
                    ((ClientActivite) activite).onClickAjouterClient(null);
                }
                return true;
            }
            targetActivity = CreerClientActivite.class;
        }
        else if (itemId == R.id.nav_creer_commande) {
            targetActivity = RechercheClientActivite.class;
            pageName = "Création d'une commande";
        }
        else if (itemId == R.id.nav_synchro_donnees) {
            if (activite instanceof AccueilActivite) {
                ((AccueilActivite) activite).lancerMultiSynchronisationDepuisMenu();
            } else {
                Intent intent = new Intent(activite, AccueilActivite.class);
                intent.putExtra("LANCER_SYNC", true);
                activite.startActivity(intent);
            }
            fermerTiroir(tiroir);
            return true;
        }
        else if (itemId == R.id.nav_envoi_donnees) {
            if (activite instanceof AccueilActivite) {
                ((AccueilActivite) activite).onClickEnvoyerDonnees(null);
            } else {
                Intent intent = new Intent(activite, AccueilActivite.class);
                intent.putExtra("ACTION_ENVOI", true);
                activite.startActivity(intent);
            }
            fermerTiroir(tiroir);
            return true;
        }

        if (targetActivity != null) {
            if (activite.getClass().equals(targetActivity)) {
                Toast.makeText(activite, "Vous êtes déjà sur la page : "
                                              + pageName, Toast.LENGTH_SHORT).show();
            } else {
                Intent intent = new Intent(activite, targetActivity);
                activite.startActivity(intent);
            }
        }
        fermerTiroir(tiroir);
        return true;
    }
}