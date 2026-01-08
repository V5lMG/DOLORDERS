package fr.dolorders.controller;

import android.os.Bundle;
import fr.dolorders.R;

// /!\ On hérite de BaseActivity, qui est la classe gérant la logique métier du header
public class OrderFormActivity extends ToolbarMereActivite {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.recherche_client_pour_commande);

        // Appel à la méthode de la classe mère pour construire la Toolbar
        // Param 1 : Titre de la page
        // Param 2 : Icône spécifique à la page
        configurerEntete(R.string.titre_recherche_client, R.drawable.icone_caddie);

        // TODO: Contenu de la page
    }
}