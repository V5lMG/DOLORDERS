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
// /!\ On hérite de BaseActivity, qui est la classe gérant la logique métier du header
public class CommandeActivite extends ToolbarMereActivite {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.liste_client_pour_commande);

        // Appel à la méthode de la classe mère pour construire la Toolbar
        // Param 1 : Titre de la page
        // Param 2 : Icône spécifique à la page
        configurerEntete(R.string.titre_recherche_client, R.drawable.icone_caddie);

        // TODO: Contenu de la page
    }
}