package fr.dolorders.modele.reseau;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

public final class EtatReseau {

    private EtatReseau() { }

    public interface ReseauListener {
        void onConnecte();
        void onDeconnecte();
    }

    public static boolean estConnecte(Context context) {

        if (context == null) {
            return false;
        }

        ConnectivityManager cm =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm == null) {
            return false;
        }

        Network network = cm.getActiveNetwork();
        if (network == null) {
            return false;
        }

        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        if (caps == null) {
            return false;
        }

        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    public static ConnectivityManager.NetworkCallback demarrerSurveillance(
            Context context, ReseauListener listener) {

        ConnectivityManager cm =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm == null || listener == null) {
            return null;
        }

        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .build();

        ConnectivityManager.NetworkCallback callback =
                new ConnectivityManager.NetworkCallback() {

                    @Override
                    public void onAvailable(Network network) {
                        // Ne pas décider ici définitivement
                        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
                        if (estValide(caps)) {
                            listener.onConnecte();
                        }
                    }

                    @Override
                    public void onCapabilitiesChanged(
                            Network network, NetworkCapabilities caps) {

                        if (estValide(caps)) {
                            listener.onConnecte();
                        } else {
                            listener.onDeconnecte();
                        }
                    }

                    @Override
                    public void onLost(Network network) {
                        listener.onDeconnecte();
                    }
                };

        cm.registerNetworkCallback(request, callback);
        return callback;
    }

    public static void arreterSurveillance(
            Context context, ConnectivityManager.NetworkCallback callback) {

        ConnectivityManager cm =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm != null && callback != null) {
            cm.unregisterNetworkCallback(callback);
        }
    }

    private static boolean estValide(NetworkCapabilities caps) {
        return caps != null
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
}
