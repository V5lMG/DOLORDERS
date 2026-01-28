/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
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
 * Accès unique à la persistance de session (URL, token, identité).
 * Responsabilité: lecture/écriture des données de session via FichierUtilitaire.
 */
public class StockageSession {

    private final Context contexteApp;

    public StockageSession(Context contexte) {
        this.contexteApp = contexte.getApplicationContext();
    }

    public void sauvegarderUrlEtHistorique(String url) {
        if (url == null || url.trim().isEmpty()) return;
        FichierUtilitaire.sauvegarderUrlEtHistorique(contexteApp, url.trim());
    }

    public Set<String> lireHistoriqueUrlsSet() {
        Set<String> set = FichierUtilitaire.getHistoriqueUrls(contexteApp);
        return (set != null) ? set : new LinkedHashSet<>();
    }

    public List<String> lireHistoriqueUrlsListe() {
        return new ArrayList<>(lireHistoriqueUrlsSet());
    }

    public void sauvegarderTokenSecurise(String token) {
        if (token == null || token.trim().isEmpty()) return;
        SecuriteToken.stockerTokenSecurise(contexteApp, token.trim());
    }

    public String recupererTokenSecurise() {
        String token = SecuriteToken.lireTokenSecurise(contexteApp);
        return (token != null && !token.trim().isEmpty()) ? token.trim() : null;
    }

    /**
     * Récupère l'URL de base de l'API Dolibarr actuellement configurée.
     * <p>
     * Cette méthode effectue un nettoyage systématique (trim) pour éviter les
     * erreurs HTTP causées par des espaces invisibles copier-collés par l'utilisateur.
     * </p>
     *
     * @return L'URL assainie, ou null si aucune configuration valide n'est trouvée.
     */
    public String recupererUrl() {
        String url = FichierUtilitaire.getUrlCourante(contexteApp);
        return (url != null && !url.trim().isEmpty()) ? url.trim() : null;
    }
}
