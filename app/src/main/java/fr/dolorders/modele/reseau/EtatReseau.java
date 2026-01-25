package fr.dolorders.modele.reseau;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

public final class EtatReseau {

    private static ConnectivityManager.NetworkCallback callback;

    private EtatReseau() { }

    public interface ReseauListener {
        void onConnecte();
        void onDeconnecte();
    }

    public static boolean estConnecte(Context context) {

        boolean connecte = false;

        if (context != null) {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

            if (cm != null) {
                Network reseau = cm.getActiveNetwork();

                if (reseau != null) {
                    NetworkCapabilities caps = cm.getNetworkCapabilities(reseau);

                    if (caps != null) {
                        connecte =
                                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                                        && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                    }
                }
            }
        }

        return connecte;
    }

    public static void demarrerSurveillance(Context context, ReseauListener listener) {

        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm != null) {

            NetworkRequest request = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();

            callback = new ConnectivityManager.NetworkCallback() {

                @Override
                public void onAvailable(Network network) {
                    if (estReseauValide(cm, network)) {
                        listener.onConnecte();
                    }
                }

                @Override
                public void onLost(Network network) {
                    listener.onDeconnecte();
                }
            };

            cm.registerNetworkCallback(request, callback);
        }
    }

    public static void arreterSurveillance(Context context) {

        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm != null) {
            if (callback != null) {
                cm.unregisterNetworkCallback(callback);
                callback = null;
            }
        }
    }

    private static boolean estReseauValide(ConnectivityManager cm, Network network) {

        boolean valide = false;

        NetworkCapabilities caps = cm.getNetworkCapabilities(network);

        if (caps != null) {
            valide =
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                            && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        }

        return valide;
    }
}