package fr.dolorders.controleur;

import android.os.Bundle;
import fr.dolorders.R;

public class CommandeActivite extends BaseActivite {

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_selection_client; // nouveau layout content
    }

    @Override
    protected int getNumeroPageAide() {
        return 0;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_commandes, R.mipmap.ic_account_circle, true);
    }
}
