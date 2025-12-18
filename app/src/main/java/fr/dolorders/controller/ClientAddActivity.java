/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * ClientAddActivity.java
 */
package fr.dolorders.controller;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import fr.dolorders.R;

/**
 * Activité permettant la saisie et la création d'un nouveau client.
 *
 * @author  Valentin MUNIER-GENIE
 */
public class ClientAddActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.client_add);

    }
}