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
        // Récupération des données saisies

        // Traitement métier

        // une fois le traitement fini, on change de page
        Intent intention = new Intent(this, ChoixClientActivite.class);
        startActivity(intention);
    }
}
