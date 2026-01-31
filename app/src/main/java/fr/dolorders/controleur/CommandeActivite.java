/*
 * Pas de copyright ni de droit d'auteur           28/01/2026
 * CommandeActivite.java
 */
package fr.dolorders.controleur;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import fr.dolorders.R;

/**
 * Activité affichant l'état des commandes stockées.
 * Utilise le layout donnee_stockee_commande.xml qui contient
 * un message de liste vide et un bouton de synchronisation.
 *
 * @author Roidrigo Xavier Taborda
 */
public class CommandeActivite extends BaseActivite {

    /** Vue texte affichant que la liste est vide. */
    private TextView txtListeVide;

    /**
     * Retourne le layout fourni par vos soins.
     * Assurez-vous que le fichier s'appelle bien donnee_stockee_commande.xml
     *
     * @return identifiant du layout
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.donnee_stockee_commande;
    }

    /**
     * Définit la page du manuel d'utilisation associée à cet écran spécifique.
     *
     * @return Le numéro de page (4) correspondant à la documentation de cette fonctionnalité.
     */
    @Override
    protected int getNumeroPageAide() {
        return 7;
    }

    /**
     * Initialise l'activité : entête, vues, et chargement des données.
     *
     * @param savedInstanceState état sauvegardé
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuration de l'entête : Titre "Commandes", icône commande, header bas visible
        configurerEntete(R.string.menu_commandes, R.drawable.ic_commande, true);

        initialiserVues();
    }

    /**
     * Récupère les éléments graphiques du XML.
     */
    private void initialiserVues() {
        // Liaison avec l'ID défini dans votre XML
        txtListeVide = findViewById(R.id.txt_liste_vide_commandes);
    }

    /**
     * Méthode OBLIGATOIRE car définie dans votre XML :
     * android:onClick="onClickTraiterCommandes"
     *
     * @param v La vue (bouton) qui a été cliquée
     */
    public void onClickTraiterCommandes(View v) {
        // Simple feedback visuel pour l'instant
        Toast.makeText(this, "Synchronisation des commandes...", Toast.LENGTH_SHORT).show();

        // TODO : Ajoutez ici la logique pour envoyer les commandes vers Dolibarr
    }
}