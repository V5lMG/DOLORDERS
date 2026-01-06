/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * AccueilActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import fr.dolorders.R;

/**
 * AccueilActivite est l'activité principale de l'application DolOrders.
 *
 * <p>Elle utilise la déclaration des Listeners directement dans le fichier XML (layout)
 * pour simplifier le code de la méthode onCreate, conformément aux pratiques
 * enseignées pour la gestion basique des événements.</p>
 *
 * @author Valentin MUNIER-GENIE
 */
public class AccueilActivite extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.accueil);
    }

    /**
     * Méthode appelée lors du clic sur le bouton "Créer un client".
     * Liée via android:onClick="onClickCreerClient" dans le XML.
     *
     * @param v La vue qui a déclenché l'événement (le bouton)
     */
    public void onClickCreerClient(View v) {
        Intent intent = new Intent(AccueilActivite.this, ClientActivite.class);
        startActivity(intent);
    }

    /**
     * Méthode appelée lors du clic sur le bouton "Créer une commande".
     * Liée via android:onClick="onClickCreerCommande" dans le XML.
     *
     * @param v La vue qui a déclenché l'événement
     */
    public void onClickCreerCommande(View v) {
        Intent intent = new Intent(AccueilActivite.this, CommandeActivite.class);
        startActivity(intent);
    }

    /**
     * Méthode appelée lors du clic sur le bouton "Envoyer les données".
     * Liée via android:onClick="onClickEnvoyerDonnees" dans le XML.
     *
     * @param v La vue qui a déclenché l'événement
     */
    public void onClickEnvoyerDonnees(View v) {
        Intent intent = new Intent(AccueilActivite.this, DonneeAEnvoyerActivite.class);
        startActivity(intent);
    }

    /**
     * Méthode appelée lors du clic sur le bouton "Recharger les données".
     * Liée via android:onClick="onClickRechargerDonnees" dans le XML.
     *
     * @param v La vue qui a déclenché l'événement
     */
    public void onClickRechargerDonnees(View v) {
        // Envoi d'un message utilisateur (Toast) comme vu dans le cours pour les feedbacks simples
        Toast.makeText(this, "Fonctionnalité d'envoi à venir", Toast.LENGTH_SHORT).show();
    }
}