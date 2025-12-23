/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * OrderChoiceActivity.java
 */
package fr.dolorders.controller;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import fr.dolorders.R;

/**
 * Activité permettant de filter les clients pour pouvoir créer une nouvelle commande.
 *
 * @author  Valentin MUNIER-GENIE
 */
public class OrderChoiceActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.order_client_choice);

    }
}