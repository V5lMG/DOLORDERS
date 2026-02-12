/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * RechercheClientActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.google.android.material.textfield.TextInputEditText;

import fr.dolorders.R;
import fr.dolorders.modele.service.RechercheClientService;
import fr.dolorders.modele.service.ResumeCommandeService;

/**
 * Activité permettant de rechercher un client via plusieurs critères de filtrage.
 * Cette page est la première étape du processus de création d'une commande.
 * @author Xavier Taborda Rodrigo
 */
public class RechercheClientActivite extends BaseActivite {

    // Clés pour passer les filtres dans l'Intent
    public static final String EXTRA_FILTRE_ID = "filtre_id";
    public static final String EXTRA_FILTRE_NOM = "filtre_nom";
    public static final String EXTRA_FILTRE_ADRESSE = "filtre_adresse";
    public static final String EXTRA_FILTRE_CP = "filtre_cp";
    public static final String EXTRA_FILTRE_VILLE = "filtre_ville";
    public static final String EXTRA_FILTRE_TEL = "filtre_tel";

    private TextInputEditText champSaisieId;
    private TextInputEditText champSaisieNom;
    private TextInputEditText champSaisieAdresse;
    private TextInputEditText champSaisieCp;
    private TextInputEditText champSaisieVille;
    private TextInputEditText champSaisieTel;

    // Le Modèle
    private RechercheClientService service;

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_recherche_client;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_recherche_client_titre, R.drawable.ic_caddie, true);

        // On s'assure de vider la mémoire (panier fantôme) avant de commencer une nouvelle commande.
        // Cela évite de récupérer des articles d'une ancienne visualisation ou d'un abandon précédent.
        ResumeCommandeService serviceNettoyage = new ResumeCommandeService();
        serviceNettoyage.getLignesCommande().clear();
        serviceNettoyage.setClient(null);

        // Initialisation du Service
        service = new RechercheClientService();

        champSaisieId = findViewById(R.id.saisie_recherche_id);
        champSaisieNom = findViewById(R.id.saisie_recherche_nom);
        champSaisieAdresse = findViewById(R.id.saisie_recherche_adresse);
        champSaisieCp = findViewById(R.id.saisie_recherche_cp);
        champSaisieVille = findViewById(R.id.saisie_recherche_ville);
        champSaisieTel = findViewById(R.id.saisie_recherche_tel);
    }

    /**
     * Action déclenchée par le bouton "Filtrer les clients".
     * Récupère les saisies (filtrage) et lance l'activité de sélection.
     * @param v La vue (bouton) qui a déclenché l'événement.
     */
    public void rechercherClients(View v) {
        // Récupération des données saisies (si null, on prend chaîne vide)
        String id = service.lireChamp(champSaisieId);
        String nom = service.lireChamp(champSaisieNom);
        String adresse = service.lireChamp(champSaisieAdresse);
        String cp = service.lireChamp(champSaisieCp);
        String ville = service.lireChamp(champSaisieVille);
        String tel = service.lireChamp(champSaisieTel);

        Intent intention = new Intent(this, ChoixClientActivite.class);
        intention.putExtra(EXTRA_FILTRE_ID, id);
        intention.putExtra(EXTRA_FILTRE_NOM, nom);
        intention.putExtra(EXTRA_FILTRE_ADRESSE, adresse);
        intention.putExtra(EXTRA_FILTRE_CP, cp);
        intention.putExtra(EXTRA_FILTRE_VILLE, ville);
        intention.putExtra(EXTRA_FILTRE_TEL, tel);

        startActivity(intention);
    }

    /**
     * Action déclenchée par le bouton "Croix"
     * Vide tous les champs de saisie.
     * @param v La vue (bouton) qui a déclenché l'événement.
     */
    public void effacerFiltres(View v) {
        champSaisieId.setText("");
        champSaisieNom.setText("");
        champSaisieAdresse.setText("");
        champSaisieCp.setText("");
        champSaisieVille.setText("");
        champSaisieTel.setText("");
    }
}
