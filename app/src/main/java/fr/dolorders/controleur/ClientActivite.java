/*
 * Pas de copyright ni de droit d'auteur           28/01/2026
 * ClientActivite.java
 */
package fr.dolorders.controleur;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import fr.dolorders.R;

/**
 * Activité affichant l'état des données clients stockées.
 * Utilise le layout donnee_stockee_client.xml qui contient
 * un message de liste vide et un bouton de synchronisation.
 *
 * @author Valentin Munier-Génie
 */
public class ClientActivite extends BaseActivite {

    /** Vue texte affichant que la liste est vide. */
    private TextView txtListeVide;

    /**
     * Retourne le layout fourni par vos soins.
     *
     * @return R.layout.donnee_stockee_client
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.donnee_stockee_client;
    }

    /**
     * Définit la page du manuel d'utilisation associée à cet écran spécifique.
     *
     * @return Le numéro de page correspondant à la documentation de cette fonctionnalité.
     */
    @Override
    protected int getNumeroPageAide() {
        return 1;
    }

    /**
     * Initialise l'activité et configure l'entête.
     *
     * @param savedInstanceState état sauvegardé
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuration de l'entête : Titre "Clients", icône client, header bas visible
        configurerEntete(R.string.menu_clients, R.drawable.ic_client, true);

        // Liaison des vues présentes dans votre XML
        initialiserVues();
    }

    /**
     * Récupère les éléments graphiques du XML.
     */
    private void initialiserVues() {
        txtListeVide = findViewById(R.id.txt_liste_vide);
        // Le bouton est géré via l'attribut onClick dans le XML
    }

    /**
     * Méthode OBLIGATOIRE car définie dans votre XML :
     * android:onClick="onClickTraiterDonnees"
     *
     * @param v La vue (bouton) qui a été cliquée
     */
    public void onClickTraiterDonnees(View v) {
        // Pour l'instant, un simple Toast pour confirmer que le clic fonctionne
        Toast.makeText(this, "Synchronisation des clients...", Toast.LENGTH_SHORT).show();

        // TODO : Ajoutez ici la logique pour lancer la synchronisation réelle
    }
}