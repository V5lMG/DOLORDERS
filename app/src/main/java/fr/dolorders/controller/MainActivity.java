/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * MainActivity.java
 */
package fr.dolorders.controller;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import fr.dolorders.R;

/**
 * MainActivity est l'activité principale de l'application DolOrders.
 * <p>
 * Cette activité sert de point d'entrée et permet d'accéder aux différentes
 * fonctionnalités de l'application en fonction de la navigation définie.
 * </p>
 *
 * <p>Responsabilités principales :</p>
 * <ul>
 *     <li>Initialiser l'affichage de l'écran principal</li>
 *     <li>Gérer les éventuels boutons ou liens menant aux autres écrans</li>
 *     <li>Appliquer la configuration visuelle Edge-to-Edge</li>
 *     <li>Préparer les éléments d'interface nécessaires au lancement</li>
 * </ul>
 *
 * @author TODO
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    // TODO : Ajouter la navigation vers les autres activités
}