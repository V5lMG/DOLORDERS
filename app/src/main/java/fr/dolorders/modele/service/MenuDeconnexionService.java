/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * MenuDeconnexionService.java
 */
package fr.dolorders.modele.service;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.widget.PopupMenu;

import fr.dolorders.R;
import fr.dolorders.controleur.ConnexionActivite;

/**
 * Service UI pour la gestion du menu utilisateur et de la déconnexion.
 * Gère l'affichage du PopupMenu et le nettoyage des données via PreferenceService.
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 */
public class MenuDeconnexionService {

    /** Service de gestion des données (Identité, Token). */
    private final PreferenceService preferenceService;

    /**
     * Initialise le service de déconnexion.
     *
     * @param context contexte pour initialiser l'accès aux fichiers
     */
    public MenuDeconnexionService(Context context) {
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Attache le menu utilisateur à une vue ancre (bouton, image...).
     *
     * @param activite activité hôte (pour le contexte UI)
     * @param anchorView vue sur laquelle on clique pour ouvrir le menu
     */
    public void attacherMenuUtilisateur(Activity activite, View anchorView) {
        if (anchorView != null) {
            anchorView.setOnClickListener(
                    v -> afficherMenu(activite, anchorView)
            );
        }
    }

    /**
     * Construit et affiche le popup menu.
     *
     * @param activite activité hôte
     * @param anchorView vue ancre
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
     * Exécute la logique de déconnexion :
     * 1. Affiche un feedback utilisateur.
     * 2. Nettoie les données (Identité + Token).
     * 3. Redirige vers l'écran de connexion.
     *
     * @param activite activité courante à fermer
     */
    private void deconnecter(Activity activite) {
        Toast.makeText(
                activite,
                R.string.deconnexion_toast,
                Toast.LENGTH_SHORT
        ).show();

        preferenceService.effacerIdentite();
        preferenceService.effacerToken();

        Intent intent = new Intent(activite, ConnexionActivite.class);

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        activite.startActivity(intent);
        activite.finish();
    }
}