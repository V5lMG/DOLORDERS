/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * EtatReseau.java
 */
package fr.dolorders.modele.reseau;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;

/**
 * Fournit l'état de la connectivité réseau de l'appareil.
 */
public final class EtatReseau {

    private EtatReseau() {}

    /**
     * Vérifie si l'appareil a une connexion internet active.
     * @param context Le contexte de l'application
     * @return true si connecté, false sinon.
     */
    public static boolean estConnecte(Context context) {
        // TODO
        return false;
    }
}