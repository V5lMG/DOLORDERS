/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * MenuDeconnexionService.java
 */
package fr.dolorders.modele.service;

import static fr.dolorders.utilitaire.SecuriteToken.effacerTokenSecurise;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.widget.PopupMenu;

import fr.dolorders.R;
import fr.dolorders.controleur.ConnexionActivite;
import fr.dolorders.utilitaire.FichierUtilitaire;

/**
 * Service UI pour le menu utilisateur.
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 */
public class MenuDeconnexionService {

    /**
     * Attache le menu utilisateur à une vue ancre.
     *
     * @param activite activité hôte
     * @param anchorView vue ancre du menu
     */
    public void attacherMenuUtilisateur(
            Activity activite,
            View anchorView
    ) {
        if (anchorView != null) {
            anchorView.setOnClickListener(
                    v -> afficherMenu(activite, anchorView)
            );
        }
    }

    /**
     * Affiche un popup de menu utilisateur.
     *
     * @param activite activité hôte
     * @param anchorView vue ancre du menu
     */
    private void afficherMenu(Activity activite, View anchorView) {
        PopupMenu popup = new PopupMenu(activite, anchorView);
        popup.getMenuInflater().inflate(
                R.menu.menu_deconnexion,
                popup.getMenu()
        );

        popup.setOnMenuItemClickListener(item -> {
            boolean handled = false;

            if (item.getItemId() == R.id.action_deconnexion) {
                deconnecter(activite);
                handled = true;
            }

            return handled;
        });

        popup.show();
    }

    /**
     * Déconnecte l'utilisateur et revient à la connexion.
     *
     * @param activite activité courante
     */
    private void deconnecter(Activity activite) {
        Toast.makeText(
                activite,
                R.string.deconnexion_toast,
                Toast.LENGTH_SHORT
        ).show();

        FichierUtilitaire.effacerIdentite(activite);
        effacerTokenSecurise(activite);

        Intent intent = new Intent(activite, ConnexionActivite.class);
        intent.setFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        activite.startActivity(intent);
        activite.finish();
    }
}
