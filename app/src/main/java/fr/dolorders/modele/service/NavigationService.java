/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * NavigationService.java
 */
package fr.dolorders.modele.service;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import fr.dolorders.R;

/**
 * Service de navigation via DrawerLayout.
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 */
public class NavigationService {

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
        String pageName = "";

        if (itemId == R.id.nav_clients) {
            pageName = "Créer un client";
        } else if (itemId == R.id.nav_commandes) {
            pageName = "Créer une commande";
        } else if (itemId == R.id.nav_envoi_donnees) {
            pageName = "Envoyer les données";
        } else if (itemId == R.id.nav_synchro_donnees) {
            pageName = "Recharger les données";
        }

        if (activite.getClass().equals(targetActivity)) {
            Toast.makeText(
                    activite,
                    "Vous êtes déjà sur la page : " + pageName,
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            Intent intent = new Intent(activite, targetActivity);
            activite.startActivity(intent);
        }

        fermerTiroir(tiroir);
        return true;
    }
}