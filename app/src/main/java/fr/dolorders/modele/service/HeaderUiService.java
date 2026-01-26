/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * HeaderUiService.java
 */
package fr.dolorders.modele.service;

import android.app.Activity;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import fr.dolorders.R;
import fr.dolorders.utilitaire.FichierUtilitaire;

/**
 * Service UI pour configurer le header.
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 */
public class HeaderUiService {

    /**
     * Applique un titre et une icône au header.
     *
     * @param titre zone du titre
     * @param icone zone de l'icône
     * @param titreResId resId du titre (0 = ignorer)
     * @param iconeResId resId de l'icône (0 = ignorer)
     */
    public void appliquerTitreEtIcone(TextView titre, ImageView icone,
                                      int titreResId, int iconeResId) {

        appliquerTexteSiResId(titre, titreResId);
        appliquerImageSiResId(icone, iconeResId);
    }

    /**
     * Applique le nom de l'utilisateur.
     *
     * @param activite activité source des données
     * @param zoneNom zone d'affichage du nom
     */
    public void appliquerNomUtilisateur(Activity activite, TextView zoneNom) {
        if (zoneNom != null) {
            String affichage = buildNomUtilisateur(activite);
            if (affichage.isEmpty()) {
                zoneNom.setText(R.string.toolbar_utilisateur_defaut);
            } else {
                zoneNom.setText(affichage);
            }
        }
    }

    /**
     * Affiche ou masque le bas du header.
     *
     * @param containerHeaderBas conteneur ciblé
     * @param afficherBasHeader true pour afficher
     */
    public void configurerAffichageBasHeader(View containerHeaderBas, boolean afficherBasHeader) {
        setVisibilite(containerHeaderBas, afficherBasHeader);
    }

    /**
     * Active le mode "standard" (titre).
     *
     * @param containerTitreStandard conteneur du titre
     * @param containerOngletsSynchro conteneur des onglets
     */
    public void activerModeStandard(View containerTitreStandard, View containerOngletsSynchro) {
        setVisibilite(containerOngletsSynchro, false);
        setVisibilite(containerTitreStandard, true);
    }

    /**
     * Active le mode "onglets" (clients/commandes).
     *
     * @param containerTitreStandard conteneur du titre
     * @param containerOngletsSynchro conteneur des onglets
     */
    public void activerModeOnglets(View containerTitreStandard, View containerOngletsSynchro) {
        setVisibilite(containerTitreStandard, false);
        setVisibilite(containerOngletsSynchro, true);
    }

    /**
     * Attache les actions et styles aux onglets.
     *
     * @param activite activité hôte
     * @param btnClients onglet "clients"
     * @param btnCommandes onglet "commandes"
     * @param actionClients action au clic "clients"
     * @param actionCommandes action au clic "commandes"
     */
    public void attacherOnglets(Activity activite, TextView btnClients,
                                TextView btnCommandes, View.OnClickListener actionClients,
                                View.OnClickListener actionCommandes) {
        attacherOngletClients(
                activite,
                btnClients,
                btnCommandes,
                actionClients
        );

        attacherOngletCommandes(
                activite,
                btnClients,
                btnCommandes,
                actionCommandes
        );

        majStyleOnglets(activite, btnClients, btnCommandes, true);
    }

    /**
     * Met à jour le style des onglets.
     *
     * @param activite activité hôte
     * @param btnClients onglet "clients"
     * @param btnCommandes onglet "commandes"
     * @param isClientsActif true si "clients" est actif
     */
    private void majStyleOnglets(Activity activite, TextView btnClients,
                                 TextView btnCommandes, boolean isClientsActif) {

        boolean boutonsOk = (btnClients != null && btnCommandes != null);

        if (boutonsOk) {
            int blanc = ContextCompat.getColor(activite, R.color.white);
            int bleu = ContextCompat.getColor(activite, R.color.primary_blue);

            appliquerStyleOnglets(
                    btnClients,
                    btnCommandes,
                    isClientsActif,
                    bleu,
                    blanc
            );
        }
    }

    /**
     * Applique un texte si le resId est valide.
     *
     * @param zone zone cible
     * @param resId resId du texte (0 = ignorer)
     */
    private void appliquerTexteSiResId(TextView zone, int resId) {
        if (zone != null && resId != 0) {
            zone.setText(resId);
        }
    }

    /**
     * Applique une image si le resId est valide.
     *
     * @param zone zone cible
     * @param resId resId de l'image (0 = ignorer)
     */
    private void appliquerImageSiResId(ImageView zone, int resId) {
        if (zone != null && resId != 0) {
            zone.setImageResource(resId);
        }
    }

    /**
     * Construit le nom complet affichable.
     *
     * @param activite activité source des données
     * @return nom complet, ou vide si absent
     */
    private String buildNomUtilisateur(Activity activite) {
        String prenom = FichierUtilitaire.getPrenom(activite);
        String nom = FichierUtilitaire.getNom(activite);
        boolean aDuContenu = (!prenom.isEmpty() || !nom.isEmpty());

        String resultat = "";
        if (aDuContenu) {
            resultat = nom + " " + prenom;
        }

        return resultat;
    }

    /**
     * Définit la visibilité du conteneur.
     *
     * @param vue vue cible
     * @param visible true pour VISIBLE
     */
    private void setVisibilite(View vue, boolean visible) {
        if (vue != null) {
            if (visible) {
                vue.setVisibility(View.VISIBLE);
            } else {
                vue.setVisibility(View.GONE);
            }
        }
    }

    /**
     * Attache le clic sur l'onglet "clients".
     *
     * @param activite activité hôte
     * @param btnClients onglet "clients"
     * @param btnCommandes onglet "commandes"
     * @param actionClients action au clic
     */
    private void attacherOngletClients(Activity activite, TextView btnClients,
                                       TextView btnCommandes, View.OnClickListener actionClients) {
        if (btnClients != null) {
            btnClients.setOnClickListener(v -> {
                majStyleOnglets(activite, btnClients, btnCommandes, true);
                if (actionClients != null) {
                    actionClients.onClick(v);
                }
            });
        }
    }

    /**
     * Attache le clic sur l'onglet "commandes".
     *
     * @param activite activité hôte
     * @param btnClients onglet "clients"
     * @param btnCommandes onglet "commandes"
     * @param actionCommandes action au clic
     */
    private void attacherOngletCommandes(Activity activite, TextView btnClients,
                                         TextView btnCommandes, View.OnClickListener actionCommandes) {
        if (btnCommandes != null) {
            btnCommandes.setOnClickListener(v -> {
                majStyleOnglets(
                        activite,
                        btnClients,
                        btnCommandes,
                        false
                );
                if (actionCommandes != null) {
                    actionCommandes.onClick(v);
                }
            });
        }
    }

    /**
     * Applique le style actif/inactif. TODO enlever si pas besoin
     *
     * @param btnClients onglet "clients"
     * @param btnCommandes onglet "commandes"
     * @param clientsActif true si "clients" est actif
     * @param couleurActive couleur du texte actif
     * @param couleurInactive couleur du texte inactif
     */
    private void appliquerStyleOnglets(TextView btnClients, TextView btnCommandes,
                                       boolean clientsActif, int couleurActive,
                                       int couleurInactive) {
        if (clientsActif) {
            appliquerOngletActif(btnClients, couleurActive);
            appliquerOngletInactif(btnCommandes, couleurInactive);
        } else {
            appliquerOngletInactif(btnClients, couleurInactive);
            appliquerOngletActif(btnCommandes, couleurActive);
        }
    }

    /**
     * Applique le style d'un onglet actif.
     *
     * @param onglet onglet ciblé
     * @param couleurTexte couleur du texte
     */
    private void appliquerOngletActif(TextView onglet, int couleurTexte) {
        onglet.setBackgroundResource(R.drawable.bg_onglet_actif);
        onglet.setTextColor(couleurTexte);
    }

    /**
     * Applique le style d'un onglet inactif.
     *
     * @param onglet onglet ciblé
     * @param couleurTexte couleur du texte
     */
    private void appliquerOngletInactif(TextView onglet, int couleurTexte) {
        onglet.setBackgroundResource(R.drawable.bg_onglet_inactif);
        onglet.setTextColor(couleurTexte);
    }
}