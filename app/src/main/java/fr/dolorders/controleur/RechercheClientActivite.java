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

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_recherche_client;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_recherche_client_titre, R.mipmap.ic_caddie, true);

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
        String id = lireChamp(champSaisieId);
        String nom = lireChamp(champSaisieNom);
        String adresse = lireChamp(champSaisieAdresse);
        String cp = lireChamp(champSaisieCp);
        String ville = lireChamp(champSaisieVille);
        String tel = lireChamp(champSaisieTel);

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
     * Utilitaire pour lire le texte d'un champ en évitant de récupérer un null.
     * @param champ Le champ à lire.
     * @return Le texte du champ ou une chaîne vide si null.
     */
    private String lireChamp(TextInputEditText champ) {
        if (champ != null && champ.getText() != null) {
            return champ.getText().toString().trim();
        }
        return "";
    }
}
