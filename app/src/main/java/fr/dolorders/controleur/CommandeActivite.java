package fr.dolorders.controleur;

import android.os.Bundle;
import fr.dolorders.R;

public class CommandeActivite extends BaseActivite {

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_selection_client; // nouveau layout content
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_commandes, R.mipmap.ic_account_circle, true);
    }
}
