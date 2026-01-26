package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import fr.dolorders.R;
import fr.dolorders.modele.service.ReseauService;

public class AccueilActivite extends BaseActivite {

    private TextView texteStatutConnexion;

    private final ReseauService reseauService = new ReseauService();

    @Override
    protected int getLayoutContenu() { return R.layout.accueil; }

    @Override
    protected int getNumeroPageAide() {
        return 1;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(0, 0, false);

        binderVuesAccueil();
        appliquerStatutConnexion(reseauService.estConnecte());
    }

    @Override
    protected void onStart() {
        super.onStart();

        reseauService.demarrerSurveillance(
                this,
                widgetIconeStatutWifi, // si ton header l’affiche sur cette page (sinon null)
                new ReseauService.RappelReseau() {
                    @Override
                    public void onConnecte() {
                        appliquerStatutConnexion(true);
                    }

                    @Override
                    public void onDeconnecte() {
                        appliquerStatutConnexion(false);
                    }
                }
        );
    }

    @Override
    protected void onStop() {
        super.onStop();
        reseauService.arreterSurveillance(this);
    }

    private void binderVuesAccueil() {
        texteStatutConnexion = findViewById(R.id.texte_statut_connexion);
    }

    private void appliquerStatutConnexion(boolean connecte) {

        if (texteStatutConnexion != null) {
            if (connecte) {
                texteStatutConnexion.setText(R.string.acc_connexion_ok);
                texteStatutConnexion.setTextColor(getColor(R.color.vert));
            } else {
                texteStatutConnexion.setText(R.string.acc_connexion_ko);
                texteStatutConnexion.setTextColor(getColor(R.color.rouge));
            }
        }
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
