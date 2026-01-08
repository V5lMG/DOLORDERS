package fr.dolorders.utilitaires;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

public class UtilitaireReseau {

    /**
     * Vérifie si l'appareil a une connexion internet active.
     * @param context Le contexte de l'application
     * @return true si connecté, false sinon.
     */
    public static boolean estConnecte(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        // Récupération du réseau actif
        Network network = cm.getActiveNetwork();

        // Si network est null, on n'est pas connecté
        if (network == null) {
            return false;
        }

        // Vérification des capacités
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);

        // Est-ce que l'appareil a accès à Internet via Wifi, Données mobiles ou Ethernet
        return capabilities != null &&
                (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }
}