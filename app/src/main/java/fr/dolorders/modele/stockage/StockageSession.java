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

import fr.dolorders.modele.entite.Utilisateur;
import fr.dolorders.utilitaire.FichierUtilitaire;

/**
 * Accès unique à la persistance de session (URL, token, identité).
 * Responsabilité: lecture/écriture des données de session via FichierUtilitaire.
 */
public final class StockageSession {

    private final Context contexteApp;

    public StockageSession(Context contexte) {
        this.contexteApp = contexte.getApplicationContext();
    }

    // ---------------- URL / Historique ----------------

    public void sauvegarderUrlEtHistorique(String url) {
        if (url == null || url.trim().isEmpty()) return;
        FichierUtilitaire.sauvegarderUrlEtHistorique(contexteApp, url.trim());
    }

    public Set<String> lireHistoriqueUrlsSet() {
        Set<String> set = FichierUtilitaire.getHistoriqueUrls(contexteApp);
        return (set != null) ? set : new LinkedHashSet<>();
    }

    public List<String> lireHistoriqueUrlsListe() {
        // LinkedHashSet pour garder un ordre stable si jamais FichierUtilitaire le permet
        return new ArrayList<>(lireHistoriqueUrlsSet());
    }

    // ---------------- Token ----------------

    public void sauvegarderTokenSecurise(String token) {
        if (token == null || token.trim().isEmpty()) return;
        FichierUtilitaire.stockerTokenSecurise(contexteApp, token.trim());
    }

    public String lireTokenSecurise() {
        String token = FichierUtilitaire.lireTokenSecurise(contexteApp);
        return (token != null && !token.trim().isEmpty()) ? token.trim() : null;
    }

    public boolean sessionExiste() {
        return lireTokenSecurise() != null;
    }

    // ---------------- Identité ----------------

    public void sauvegarderIdentite(String nom, String prenom) {
        String n = (nom == null) ? "" : nom.trim();
        String p = (prenom == null) ? "" : prenom.trim();
        FichierUtilitaire.sauvegarderIdentite(contexteApp, n, p);
    }

    public void sauvegarderIdentite(Utilisateur utilisateur) {
        if (utilisateur == null) return;
        sauvegarderIdentite(utilisateur.getNom(), utilisateur.getPrenom());
    }

    // ---------------- Nettoyage session (optionnel mais utile) ----------------
    // Si tu peux ajouter ces méthodes dans FichierUtilitaire, c’est propre.
    public void viderSession() {
        // À implémenter côté FichierUtilitaire si dispo :
        // - supprimer token sécurisé
        // - supprimer identité
        // - (optionnel) ne pas supprimer l’historique URL
        // FichierUtilitaire.supprimerTokenSecurise(contexteApp);
        // FichierUtilitaire.supprimerIdentite(contexteApp);
    }
}
