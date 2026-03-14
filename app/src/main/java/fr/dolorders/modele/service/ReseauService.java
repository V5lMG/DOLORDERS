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

import fr.dolorders.R;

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
        void onConnecte();
        void onDeconnecte();
    }

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private boolean connecte;

    public boolean estConnecte() {
        return connecte;
    }

    public void demarrerSurveillance(Activity activite, ImageView iconeWifi, RappelReseau rappel) {
        if (connectivityManager == null) {
            connectivityManager = (ConnectivityManager) activite.getSystemService(Context.CONNECTIVITY_SERVICE);
        }

        // Forcer une vérification initiale de l'état
        connecte = verifierConnexionInstantanee();
        appliquerEtatReseau(iconeWifi, connecte);

        // Arrêter toute surveillance précédente pour éviter les fuites
        if (networkCallback != null) {
            arreterSurveillance(activite);
        }

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                gererChangementEtat(activite, iconeWifi, rappel, true);
            }

            @Override
            public void onLost(Network network) {
                gererChangementEtat(activite, iconeWifi, rappel, false);
            }
        };

        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        connectivityManager.registerNetworkCallback(request, networkCallback);
    }

    public void arreterSurveillance(Activity activite) {
        if (connectivityManager != null && networkCallback != null) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch (Exception e) {
                Log.e("ReseauService", "Erreur lors de l'arrêt de la surveillance", e);
            }
            networkCallback = null;
        }
    }

    private boolean verifierConnexionInstantanee() {
        if (connectivityManager == null) return false;
        Network network = connectivityManager.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void appliquerEtatReseau(ImageView iconeWifi, boolean estConnecte) {
        if (iconeWifi != null) {
            if (estConnecte) {
                iconeWifi.setImageResource(R.drawable.ic_wifi_on);
            } else {
                iconeWifi.setImageResource(R.drawable.ic_wifi_off);
            }
        }
    }

    private void gererChangementEtat(Activity activite, ImageView iconeWifi, RappelReseau rappel, boolean estConnecte) {
        if (this.connecte != estConnecte) {
            activite.runOnUiThread(() -> {
                this.connecte = estConnecte;
                appliquerEtatReseau(iconeWifi, estConnecte);

                if (rappel != null) {
                    if (estConnecte) {
                        rappel.onConnecte();
                    } else {
                        rappel.onDeconnecte();
                    }
                }
            });
        }
    }
}
