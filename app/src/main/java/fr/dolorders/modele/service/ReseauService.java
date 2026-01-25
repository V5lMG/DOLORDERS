package fr.dolorders.modele.service;

import android.app.Activity;
import android.widget.ImageView;

import fr.dolorders.modele.reseau.EtatReseau;

public class ReseauService {

    public interface RappelReseau {
        void onConnecte();
        void onDeconnecte();
    }

    private boolean connecte;

    public boolean estConnecte() {
        return connecte;
    }

    public void demarrerSurveillance(Activity activite, ImageView iconeWifi, RappelReseau rappel) {

        connecte = EtatReseau.estConnecte(activite);
        appliquerEtatReseau(iconeWifi, connecte);

        EtatReseau.demarrerSurveillance(activite, new EtatReseau.ReseauListener() {

            @Override
            public void onConnecte() {
                activite.runOnUiThread(() -> {
                    connecte = true;
                    appliquerEtatReseau(iconeWifi, true);

                    if (rappel != null) {
                        rappel.onConnecte();
                    }
                });
            }

            @Override
            public void onDeconnecte() {
                activite.runOnUiThread(() -> {
                    connecte = false;
                    appliquerEtatReseau(iconeWifi, false);

                    if (rappel != null) {
                        rappel.onDeconnecte();
                    }
                });
            }
        });
    }

    public void arreterSurveillance(Activity activite) {
        EtatReseau.arreterSurveillance(activite);
    }

    private void appliquerEtatReseau(ImageView iconeWifi, boolean estConnecte) {

        if (iconeWifi != null) {
            if (estConnecte) {
                iconeWifi.setImageResource(fr.dolorders.R.mipmap.ic_wifi_on);
            } else {
                iconeWifi.setImageResource(fr.dolorders.R.mipmap.ic_wifi_off);
            }
        }
    }
}