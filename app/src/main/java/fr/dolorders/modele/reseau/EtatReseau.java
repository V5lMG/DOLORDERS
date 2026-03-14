/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * EtatReseau.java
 */
package fr.dolorders.modele.reseau;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import androidx.annotation.NonNull;

/**
 * Fournit des utilitaires liés à l'état réseau.
 * Centralise la détection de connectivité
 * et la surveillance des changements réseau.
 *
 * @author Valentin Munier-Génie
 */
public final class EtatReseau {

    /**
     * Constructeur privé utilitaire.
     */
    private EtatReseau() {
        // vide
    }

    /**
     * Callback de notification réseau.
     */
    public interface ReseauListener {

        /**
         * Appelé lorsque le réseau devient valide.
         */
        void onConnecte();

        /**
         * Appelé lorsque le réseau est perdu
         * ou devient invalide.
         */
        void onDeconnecte();
    }

    /**
     * Indique si une connexion internet
     * valide est disponible.
     *
     * @param context contexte applicatif
     * @return true si connecté, false sinon
     */
    public static boolean estConnecte(Context context) {

        NetworkCapabilities caps = getNetworkCapabilities(context);

        return estConnexionValide(caps);
    }

    /**
     * Démarre la surveillance de la
     * connectivité réseau.
     * Notifie le listener lors des
     * changements d'état réseau.
     *
     * @param context contexte applicatif
     * @param listener écouteur réseau
     * @return callback à conserver
     */
    public static ConnectivityManager.NetworkCallback
    demarrerSurveillance(Context context,
                         ReseauListener listener) {

        ConnectivityManager cm = getConnectivityManager(context);

        if (cm == null || listener == null) {
            return null;
        }

        NetworkRequest request = buildNetworkRequest();

        ConnectivityManager.NetworkCallback callback =
                buildNetworkCallback(cm, listener);

        cm.registerNetworkCallback(request, callback);

        return callback;
    }

    /**
     * Arrête la surveillance réseau.
     *
     * @param context contexte applicatif
     * @param callback callback à libérer
     */
    public static void arreterSurveillance(
            Context context,
            ConnectivityManager.NetworkCallback callback) {

        ConnectivityManager cm = getConnectivityManager(context);

        if (cm != null && callback != null) {
            cm.unregisterNetworkCallback(callback);
        }
    }

    /**
     * Retourne le gestionnaire
     * de connectivité système.
     *
     * @param context contexte applicatif
     * @return gestionnaire réseau ou null
     */
    private static ConnectivityManager getConnectivityManager(
            Context context) {

        ConnectivityManager cm = null;

        if (context != null) {
            cm = (ConnectivityManager)
                    context.getSystemService(
                            Context.CONNECTIVITY_SERVICE);
        }

        return cm;
    }

    /**
     * Retourne les capacités réseau
     * du réseau actif.
     *
     * @param context contexte applicatif
     * @return capacités réseau ou null
     */
    private static NetworkCapabilities getNetworkCapabilities(
            Context context) {

        ConnectivityManager cm = getConnectivityManager(context);

        if (cm == null) {
            return null;
        }

        return cm.getNetworkCapabilities(cm.getActiveNetwork());
    }

    /**
     * Construit la requête réseau
     * utilisée pour la surveillance.
     * Cible les réseaux disposant
     * d'un accès internet.
     *
     * @return requête réseau
     */
    private static NetworkRequest buildNetworkRequest() {

        return new NetworkRequest.Builder()
                .addCapability(
                        NetworkCapabilities
                                .NET_CAPABILITY_INTERNET)
                .addTransportType(
                        NetworkCapabilities
                                .TRANSPORT_WIFI)
                .addTransportType(
                        NetworkCapabilities
                                .TRANSPORT_CELLULAR)
                .build();
    }

    /**
     * Construit le callback réseau
     * associé à la surveillance.
     * Gère les changements de
     * disponibilité et de capacité.
     *
     * @param cm gestionnaire réseau
     * @param listener écouteur réseau
     * @return callback réseau
     */
    private static ConnectivityManager.NetworkCallback buildNetworkCallback(
            ConnectivityManager cm,
            ReseauListener listener) {

        return new ConnectivityManager.NetworkCallback() {

            @Override
            public void onAvailable(@NonNull Network network) {
                notifierSelonCapacites(
                        listener,
                        cm.getNetworkCapabilities(network));
            }

            @Override
            public void onCapabilitiesChanged(
                    @NonNull Network network,
                    @NonNull NetworkCapabilities caps) {

                notifierSelonCapacites(listener, caps);
            }

            @Override
            public void onLost(@NonNull Network network) {
                listener.onDeconnecte();
            }
        };
    }

    /**
     * Notifie le listener selon
     * l'état des capacités réseau.
     *
     * @param listener écouteur réseau
     * @param caps capacités réseau
     */
    private static void notifierSelonCapacites(
            ReseauListener listener,
            NetworkCapabilities caps) {

        if (estConnexionValide(caps)) {
            listener.onConnecte();
        } else {
            listener.onDeconnecte();
        }
    }

    /**
     * Vérifie si les capacités réseau
     * correspondent à une connexion
     * internet valide.
     *
     * @param caps capacités réseau
     * @return true si valide, false sinon
     */
    private static boolean estConnexionValide(
            NetworkCapabilities caps) {

        return caps != null
                && caps.hasCapability(
                NetworkCapabilities
                        .NET_CAPABILITY_INTERNET)
                && caps.hasCapability(
                NetworkCapabilities
                        .NET_CAPABILITY_VALIDATED);
    }
}