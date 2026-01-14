package fr.dolorders.controleur;

import android.os.Bundle;
import fr.dolorders.R;

public class CommandeActivite extends BaseActivity {

    @Override
    protected int getLayoutContenu() {
        return R.layout.liste_client_pour_commande_contenu; // nouveau layout content
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_commandes, R.mipmap.ic_account_circle, true);
    }
}
