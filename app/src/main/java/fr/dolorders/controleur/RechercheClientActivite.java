/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * RechercheClientActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import fr.dolorders.R;

/**
 * Activité de recherche d'un client pour la création d'une commande.
 *
 * @author Xavier Taborda Rodrigo
 */
public class RechercheClientActivite extends BaseActivite {

    /** Clés de chaque filtre passées dans l'intention **/
    public static final String EXTRA_FILTRE_ID = "f_id";
    public static final String EXTRA_FILTRE_NOM = "f_nom";
    public static final String EXTRA_FILTRE_ADRESSE = "f_adresse";
    public static final String EXTRA_FILTRE_CP = "f_cp";
    public static final String EXTRA_FILTRE_VILLE = "f_ville";
    public static final String EXTRA_FILTRE_TEL = "f_tel";

    /** Zones de textes pour chaque filtre **/
    private EditText editId;
    private EditText editNom;
    private EditText editAdresse;
    private EditText editCp;
    private EditText editVille;
    private EditText editTel;

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_recherche_client;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_recherche_client_titre,
                R.drawable.ic_caddie,
                true);
        initialiserVues();
    }

    /**
     * Initialise les widgets (vues) à partir du layout.
     */
    private void initialiserVues() {
        editId = findViewById(R.id.saisie_recherche_id);
        editNom = findViewById(R.id.saisie_recherche_nom);
        editAdresse = findViewById(R.id.saisie_recherche_adresse);
        editCp = findViewById(R.id.saisie_recherche_cp);
        editVille = findViewById(R.id.saisie_recherche_ville);
        editTel = findViewById(R.id.saisie_recherche_tel);
    }

    /**
     * Action de recherche déclenchée par le bouton de validation.
     * @param v la vue qui a déclenché l'action
     */
    public void rechercherClients(View v) {
        Intent intent = new Intent(this, ChoixClientActivite.class);
        remplirIntentFiltres(intent);
        startActivity(intent);
    }

    /**
     * Remplit l'intention avec les données de recherche (filtres).
     * @param intent l'intention à remplir avec les données de recherche
     */
    private void remplirIntentFiltres(Intent intent) {
        intent.putExtra(EXTRA_FILTRE_ID, editId.getText().toString().trim());
        intent.putExtra(EXTRA_FILTRE_NOM, editNom.getText().toString().trim());
        intent.putExtra(EXTRA_FILTRE_ADRESSE, editAdresse.getText().toString().trim());
        intent.putExtra(EXTRA_FILTRE_CP, editCp.getText().toString().trim());
        intent.putExtra(EXTRA_FILTRE_VILLE, editVille.getText().toString().trim());
        intent.putExtra(EXTRA_FILTRE_TEL, editTel.getText().toString().trim());
    }

    /**
     * Action permettant d'effacer tous les filtres.
     * Déclenchée par le bouton symbolisé par une croix
     * @param v la vue qui a déclenché l'action
     */
    public void effacerFiltres(View v) {
        editId.setText("");
        editNom.setText("");
        editAdresse.setText("");
        editCp.setText("");
        editVille.setText("");
        editTel.setText("");
    }
}