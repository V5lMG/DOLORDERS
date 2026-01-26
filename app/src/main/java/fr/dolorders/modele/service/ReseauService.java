/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * ReseauService.java
 */
package fr.dolorders.modele.service;

import android.app.Activity;
import android.net.ConnectivityManager;
import android.widget.ImageView;

import fr.dolorders.modele.reseau.EtatReseau;

/**
 * Service de surveillance de l'état réseau.
 *
 * @author Valentin Munier-Génie
 * @author Erwan Thierry
 */
public class ReseauService {

    /**
     * Callback pour les changements de connectivité.
     */
    public interface RappelReseau {

        /**
         * Appelé lors d'une reconnexion réseau.
         */
        void onConnecte();

        /**
         * Appelé lors d'une perte de connexion réseau.
         */
        void onDeconnecte();
    }

    /** Callback Android utilisé par la surveillance réseau. */
    private ConnectivityManager.NetworkCallback callback;

    /** Indique si l'app est connectée au réseau. */
    private boolean connecte;

    /**
     * Retourne l'état réseau courant.
     *
     * @return true si connecté
     */
    public boolean estConnecte() {
        return connecte;
    }

    /**
     * Démarre la surveillance réseau et met à jour l'icône.
     *
     * @param activite activité hôte
     * @param iconeWifi icône wifi à mettre à jour
     * @param rappel callback optionnel
     */
    public void demarrerSurveillance(Activity activite, ImageView iconeWifi, RappelReseau rappel) {

        connecte = EtatReseau.estConnecte(activite);
        appliquerEtatReseau(iconeWifi, connecte);

        callback = EtatReseau.demarrerSurveillance(
            activite,
            new EtatReseau.ReseauListener() {

                @Override
                public void onConnecte() {
                    gererChangementEtat(
                            activite,
                            iconeWifi,
                            rappel,
                            true
                    );
                }

                @Override
                public void onDeconnecte() {
                    gererChangementEtat(
                            activite,
                            iconeWifi,
                            rappel,
                            false
                    );
                }
            }
        );
    }

    /**
     * Arrête la surveillance réseau.
     *
     * @param activite activité hôte
     */
    public void arreterSurveillance(Activity activite) {
        EtatReseau.arreterSurveillance(activite, callback);
        callback = null;
    }

    /**
     * Applique l'état réseau sur l'icône.
     *
     * @param iconeWifi icône wifi
     * @param estConnecte true si connecté
     */
    private void appliquerEtatReseau(ImageView iconeWifi, boolean estConnecte) {
        if (iconeWifi != null) {
            if (estConnecte) {
                iconeWifi.setImageResource(
                        fr.dolorders.R.drawable.ic_wifi_on
                );
            } else {
                iconeWifi.setImageResource(
                        fr.dolorders.R.drawable.ic_wifi_off
                );
            }
        }
    }

    /**
     * Gère un changement d'état réseau sur le thread UI.
     *
     * @param activite activité hôte
     * @param iconeWifi icône wifi
     * @param rappel callback optionnel
     * @param estConnecte nouvel état réseau
     */
    private void gererChangementEtat(Activity activite, ImageView iconeWifi,
                                     RappelReseau rappel, boolean estConnecte) {
        activite.runOnUiThread(() -> {
            connecte = estConnecte;
            appliquerEtatReseau(iconeWifi, estConnecte);

            notifierRappel(rappel, estConnecte);
        });
    }

    /**
     * Notifie le callback selon l'état réseau.
     *
     * @param rappel callback optionnel
     * @param estConnecte true si connecté
     */
    private void notifierRappel(RappelReseau rappel, boolean estConnecte) {
        if (rappel != null) {
            if (estConnecte) {
                rappel.onConnecte();
            } else {
                rappel.onDeconnecte();
            }
        }
    }
}