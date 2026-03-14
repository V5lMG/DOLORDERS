/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * ReseauService.java
 */
package fr.dolorders.modele.service;

import android.app.Activity;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.util.Log;
import android.widget.ImageView;

import androidx.annotation.NonNull;

import fr.dolorders.R;

/**
 * Service de surveillance de l'etat reseau.
 *
 * @author Valentin Munier-Génie
 * @author Erwan Thierry
 */
public class ReseauService {

    /**
     * Interface de rappel pour les changements de connectivite.
     */
    public interface RappelReseau {
        /** Appele lorsque la connexion est etablie. */
        void onConnecte();
        /** Appele lorsque la connexion est perdue. */
        void onDeconnecte();
    }

    /** Gestionnaire de la connectivite Android. */
    private ConnectivityManager connectivityManager;

    /** Ecouteur des evenements reseau. */
    private ConnectivityManager.NetworkCallback networkCallback;

    /** Etat actuel de la connexion. */
    private boolean connecte;

    /**
     * Indique si l'appareil est actuellement connecte a internet.
     *
     * @return True si connecte, false sinon
     */
    public boolean estConnecte() {
        return connecte;
    }

    /**
     * Lance l'ecoute en temps reel des changements d'etat du reseau.
     *
     * @param activite L'activite appelante
     * @param iconeWifi L'icone a mettre a jour selon l'etat
     * @param rappel Le callback a executer lors d'un changement
     */
    public void demarrerSurveillance(
            Activity activite, ImageView iconeWifi, RappelReseau rappel) {

        if (connectivityManager == null) {
            String srv = Context.CONNECTIVITY_SERVICE;
            connectivityManager = (ConnectivityManager) activite
                    .getSystemService(srv);
        }

        connecte = verifierConnexionInstantanee();
        appliquerEtatReseau(iconeWifi, connecte);

        if (networkCallback != null) {
            arreterSurveillance();
        }

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                gererChangementEtat(activite, iconeWifi, rappel, true);
            }

            @Override
            public void onLost(@NonNull Network network) {
                gererChangementEtat(activite, iconeWifi, rappel, false);
            }
        };

        int capaNet = NetworkCapabilities.NET_CAPABILITY_INTERNET;
        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(capaNet)
                .build();

        connectivityManager.registerNetworkCallback(request, networkCallback);
    }

    /**
     * Stoppe l'ecoute des changements d'etat du reseau.
     */
    public void arreterSurveillance() {
        if (connectivityManager != null && networkCallback != null) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch (Exception e) {
                Log.e("ReseauService", "Erreur arret surveillance", e);
            }
            networkCallback = null;
        }
    }

    /**
     * Verifie ponctuellement si une connexion internet est active.
     *
     * @return True si internet est disponible, false sinon
     */
    private boolean verifierConnexionInstantanee() {
        boolean estOk = false;

        if (connectivityManager != null) {
            Network network = connectivityManager.getActiveNetwork();
            if (network != null) {
                NetworkCapabilities cap = connectivityManager
                        .getNetworkCapabilities(network);

                int intCap = NetworkCapabilities.NET_CAPABILITY_INTERNET;
                if (cap != null && cap.hasCapability(intCap)) {
                    estOk = true;
                }
            }
        }

        return estOk;
    }

    /**
     * Modifie l'icone Wi-Fi en fonction de l'etat de la connexion.
     *
     * @param iconeWifi Le composant d'image
     * @param estConnecte L'etat de connexion a appliquer
     */
    private void appliquerEtatReseau(ImageView iconeWifi, boolean estConnecte) {
        if (iconeWifi != null) {
            if (estConnecte) {
                iconeWifi.setImageResource(R.drawable.ic_wifi_on);
            } else {
                iconeWifi.setImageResource(R.drawable.ic_wifi_off);
            }
        }
    }

    /**
     * Traite le changement d'etat et met a jour l'interface sur le thread UI.
     *
     * @param activite L'activite courante
     * @param iconeWifi L'icone a actualiser
     * @param rappel L'interface de rappel a declencher
     * @param etatConnecte Le nouvel etat de la connexion
     */
    private void gererChangementEtat(
            Activity activite,
            ImageView iconeWifi,
            RappelReseau rappel,
            boolean etatConnecte) {

        if (this.connecte != etatConnecte) {
            activite.runOnUiThread(() -> {
                this.connecte = etatConnecte;
                appliquerEtatReseau(iconeWifi, etatConnecte);

                if (rappel != null) {
                    if (etatConnecte) {
                        rappel.onConnecte();
                    } else {
                        rappel.onDeconnecte();
                    }
                }
            });
        }
    }
}