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

public class MenuService {

    public void attacherMenuUtilisateur(Activity activite, View anchorView) {
        if (anchorView != null) {
            anchorView.setOnClickListener(v -> afficherMenu(activite, anchorView));
        }
    }

    private void afficherMenu(Activity activite, View anchorView) {
        PopupMenu popup = new PopupMenu(activite, anchorView);
        popup.getMenuInflater().inflate(R.menu.menu_deconnexion_utilisateur, popup.getMenu());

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

    private void deconnecter(Activity activite) {
        Toast.makeText(activite, "Déconnexion...", Toast.LENGTH_SHORT).show();

        FichierUtilitaire.effacerIdentite(activite);
        effacerTokenSecurise(activite);

        Intent intent = new Intent(activite, ConnexionActivite.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        activite.startActivity(intent);
        activite.finish();
    }
}
