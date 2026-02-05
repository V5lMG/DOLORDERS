/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * HeaderUiService.java
 */
package fr.dolorders.modele.service;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import fr.dolorders.R;

/**
 * Service UI pour configurer le header.
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 */
public class HeaderUiService {

    /** Service d'accès aux données locales (Nom/Prénom utilisateur). */
    private final FichierService fichierService;

    /**
     * Initialise le service UI.
     *
     * @param context contexte applicatif pour initialiser l'accès aux fichiers
     */
    public HeaderUiService(Context context) {
        this.fichierService = new FichierService(context);
    }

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
     * Récupère le nom de l'utilisateur depuis le stockage et l'affiche.
     *
     * @param zoneNom zone d'affichage du nom
     */
    public void appliquerNomUtilisateur(TextView zoneNom) {
        if (zoneNom != null) { // TODO passer cette méthode dans l'objet utilisateur
            String affichage = buildNomUtilisateur();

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
     * Construit le nom complet via FichierService.
     *
     * @return nom complet "Nom Prénom", ou vide si absent
     */
    public String buildNomUtilisateur() {
        String prenom = fichierService.getPrenom();
        String nom = fichierService.getNom();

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
}