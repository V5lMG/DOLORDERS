/*
 * Pas de copyright ni de droit d'auteur           20/12/2025
 * StockageSession.java
 */
package fr.dolorders.modele.stockage;

import android.content.Context;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import fr.dolorders.utilitaire.FichierUtilitaire;
import fr.dolorders.utilitaire.SecuriteToken;

/**
 * Accès à la persistance de la session applicative.
 * Responsabilité : lecture et écriture des données
 * de session (URL, historique, token sécurisé).
 *
 * @author Valentin Munier-Génie
 * @author Erwan Thierry
 */
public class SessionStockage {

    /** Contexte applicatif utilisé pour le stockage. */
    private final Context contexteApp;

    /**
     * Construit le service avec un contexte applicatif.
     *
     * @param contexte contexte Android
     */
    public SessionStockage(Context contexte) {
        this.contexteApp = contexte.getApplicationContext();
    }

    /**
     * Sauvegarde l'URL courante et l'ajoute à l'historique.
     *
     * @param url URL à sauvegarder
     */
    public void sauvegarderUrlEtHistorique(String url) {
        boolean valide = (url != null && !url.trim().isEmpty());

        if (valide) {
            FichierUtilitaire.sauvegarderUrlEtHistorique(contexteApp, url.trim());
        }
    }

    /**
     * Retourne l'historique des URLs sous forme de Set.
     *
     * @return ensemble d'URLs, jamais null
     */
    public Set<String> lireHistoriqueUrlsSet() {
        Set<String> resultat = FichierUtilitaire.getHistoriqueUrls(contexteApp);

        if (resultat == null) {
            resultat = new LinkedHashSet<>();
        }

        return resultat;
    }

    /**
     * Retourne l'historique des URLs sous forme de liste.
     *
     * @return liste d'URLs
     */
    public List<String> lireHistoriqueUrlsListe() {
        return new ArrayList<>(lireHistoriqueUrlsSet());
    }

    /**
     * Sauvegarde un token sécurisé.
     *
     * @param token token à stocker
     */
    public void sauvegarderTokenSecurise(String token) {
        boolean valide = (token != null && !token.trim().isEmpty());

        if (valide) {
            SecuriteToken.stockerTokenSecurise(contexteApp, token.trim());
        }
    }

    /**
     * Récupère le token sécurisé stocké.
     *
     * @return token valide ou null
     */
    public String recupererTokenSecurise() {
        String token = SecuriteToken.lireTokenSecurise(contexteApp);
        String resultat = null;

        if (token != null && !token.trim().isEmpty()) {
            resultat = token.trim();
        }

        return resultat;
    }
}