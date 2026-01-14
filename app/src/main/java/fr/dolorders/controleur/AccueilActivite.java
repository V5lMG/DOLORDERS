package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import fr.dolorders.R;

public class AccueilActivite extends BaseActivity {

    @Override
    protected int getLayoutContenu() {
        return R.layout.accueil_contenu; // nouveau layout (contenu uniquement)
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(0, 0, false);
    }

    public void onClickCreerClient(View v) {
        startActivity(new Intent(this, ClientActivite.class));
    }

    public void onClickCreerCommande(View v) {
        startActivity(new Intent(this, CommandeActivite.class));
    }

    public void onClickEnvoyerDonnees(View v) {
        startActivity(new Intent(this, DonneeAEnvoyerActivite.class));
    }

    public void onClickRechargerDonnees(View v) {
        Toast.makeText(this, "Fonctionnalité d'envoi à venir", Toast.LENGTH_SHORT).show();
    }
}
