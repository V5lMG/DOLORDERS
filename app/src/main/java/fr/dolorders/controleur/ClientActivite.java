/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * ClientActivite.java
 */
package fr.dolorders.controleur;

import android.os.Bundle;

import fr.dolorders.R;

/**
 * Activité permettant la saisie et la création d'un nouveau client.
 *
 * @author  Valentin MUNIER-GENIE
 */
public class ClientActivite extends BaseActivity {

    @Override
    protected int getLayoutContenu() {
        return R.layout.ajout_client_contenu; // nouveau layout content
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_clients, R.mipmap.ic_account_circle, true); // TODO
    }
}