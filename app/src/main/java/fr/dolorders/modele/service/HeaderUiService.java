package fr.dolorders.modele.service;

import android.app.Activity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import fr.dolorders.R;
import fr.dolorders.utilitaire.FichierUtilitaire;

public class HeaderUiService {

    public void appliquerTitreEtIcone(TextView titre, ImageView icone, int titreResId, int iconeResId) {
        if (titre != null) {
            if (titreResId != 0) {
                titre.setText(titreResId);
            }
        }

        if (icone != null) {
            if (iconeResId != 0) {
                icone.setImageResource(iconeResId);
            }
        }
    }

    public void appliquerNomUtilisateur(Activity activite, TextView zoneNom) {
        if (zoneNom != null) {
            String prenom = FichierUtilitaire.getPrenom(activite);
            String nom = FichierUtilitaire.getNom(activite);

            if (!prenom.isEmpty() || !nom.isEmpty()) {
                zoneNom.setText(prenom + " " + nom);
            } else {
                zoneNom.setText(R.string.toolbar_utilisateur_demo);
            }
        }
    }

    public void configurerAffichageBasHeader(
            View containerHeaderBas,
            boolean afficherBasHeader
    ) {
        if (containerHeaderBas != null) {
            if (afficherBasHeader) {
                containerHeaderBas.setVisibility(View.VISIBLE);
            } else {
                containerHeaderBas.setVisibility(View.GONE);
            }
        }
    }

    public void activerModeStandard(View containerTitreStandard, View containerOngletsSynchro) {
        if (containerOngletsSynchro != null) {
            containerOngletsSynchro.setVisibility(View.GONE);
        }
        if (containerTitreStandard != null) {
            containerTitreStandard.setVisibility(View.VISIBLE);
        }
    }

    public void activerModeOnglets(View containerTitreStandard, View containerOngletsSynchro) {
        if (containerTitreStandard != null) {
            containerTitreStandard.setVisibility(View.GONE);
        }
        if (containerOngletsSynchro != null) {
            containerOngletsSynchro.setVisibility(View.VISIBLE);
        }
    }

    public void attacherOnglets(
            Activity activite,
            TextView btnClients,
            TextView btnCommandes,
            View.OnClickListener actionClients,
            View.OnClickListener actionCommandes
    ) {
        if (btnClients != null) {
            btnClients.setOnClickListener(v -> {
                majStyleOnglets(activite, btnClients, btnCommandes, true);
                if (actionClients != null) {
                    actionClients.onClick(v);
                }
            });
        }

        if (btnCommandes != null) {
            btnCommandes.setOnClickListener(v -> {
                majStyleOnglets(activite, btnClients, btnCommandes, false);
                if (actionCommandes != null) {
                    actionCommandes.onClick(v);
                }
            });
        }

        majStyleOnglets(activite, btnClients, btnCommandes, true);
    }

    private void majStyleOnglets(Activity activite, TextView btnClients, TextView btnCommandes, boolean isClientsActif) {
        if (btnClients == null || btnCommandes == null) {
            return;
        }

        int couleurBlanc = ContextCompat.getColor(activite, R.color.white);
        int couleurBleu = ContextCompat.getColor(activite, R.color.primary_blue);

        if (isClientsActif) {
            btnClients.setBackgroundResource(R.drawable.bg_onglet_actif);
            btnClients.setTextColor(couleurBleu);

            btnCommandes.setBackgroundResource(R.drawable.bg_onglet_inactif);
            btnCommandes.setTextColor(couleurBlanc);
        } else {
            btnClients.setBackgroundResource(R.drawable.bg_onglet_inactif);
            btnClients.setTextColor(couleurBlanc);

            btnCommandes.setBackgroundResource(R.drawable.bg_onglet_actif);
            btnCommandes.setTextColor(couleurBleu);
        }
    }
}
