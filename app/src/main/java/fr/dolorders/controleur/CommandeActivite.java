/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * CommandeActivite.java
 */
package fr.dolorders.controleur;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import fr.dolorders.R;

/**
 * Activité permettant de filter les clients pour pouvoir créer une nouvelle commande.
 *
 * @author  Valentin MUNIER-GENIE
 */
public class CommandeActivite extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.liste_client_pour_commande);

    }
}