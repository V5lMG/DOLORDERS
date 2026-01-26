package fr.dolorders.modele.service;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import fr.dolorders.R;

public class NavigationService {

    public void ouvrirTiroir(DrawerLayout tiroir) {
        if (tiroir != null) {
            tiroir.openDrawer(GravityCompat.START);
        }
    }

    public void fermerTiroir(DrawerLayout tiroir) {
        if (tiroir != null) {
            tiroir.closeDrawer(GravityCompat.START);
        }
    }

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

        if (targetActivity != null) {
            if (activite.getClass().equals(targetActivity)) {
                Toast.makeText(activite, "Vous êtes déjà sur la page : " + pageName, Toast.LENGTH_SHORT).show();
            } else {
                Intent intent = new Intent(activite, targetActivity);
                activite.startActivity(intent);
            }
        }

        fermerTiroir(tiroir);
        return true;
    }
}
