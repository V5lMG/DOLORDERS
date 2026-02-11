/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * SessionStockage.java
 */
package fr.dolorders.modele.stockage;

import android.content.Context;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import fr.dolorders.modele.service.PreferenceService;

/**
 * Accès à la persistance de la session applicative.
 * Cette classe agit comme une façade métier (Domain Service).
 * Elle valide les données (trim, null check) avant de déléguer
 * le stockage physique au PreferenceService.
 *
 * @author Valentin Munier-Génie
 * @author Erwan Thierry
 */
public class SessionStockage {

    /** Service technique gérant les fichiers et préférences. */
    private final PreferenceService preferenceService;

    /**
     * Construit le stockage de session.
     *
     * @param contexte contexte Android
     */
    public SessionStockage(Context contexte) {
        this.preferenceService = new PreferenceService(contexte);
    }

    /**
     * Sauvegarde l'URL courante et l'ajoute à l'historique.
     *
     * @param url URL à sauvegarder
     */
    public void sauvegarderUrlEtHistorique(String url) {
        boolean valide = (url != null && !url.trim().isEmpty());

        if (valide) {
            preferenceService.sauvegarderUrlEtHistorique(url.trim());
        }
    }

    /**
     * Retourne l'historique des URLs sous forme de Set.
     *
     * @return ensemble d'URLs, jamais null
     */
    public Set<String> lireHistoriqueUrlsSet() {
        Set<String> resultat = preferenceService.getHistoriqueUrls();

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
     * Sauvegarde le token de manière sécurisée.
     * Le chiffrement est géré automatiquement par le PreferenceService.
     *
     * @param token token en clair à stocker
     */
    public void sauvegarderTokenSecurise(String token) {
        boolean valide = (token != null && !token.trim().isEmpty());

        if (valide) {
            preferenceService.sauvegarderToken(token.trim());
        }
    }

    /**
     * Récupère le token sécurisé.
     * Le déchiffrement est géré automatiquement par le PreferenceService.
     *
     * @return token en clair valide ou null
     */
    public String recupererTokenSecurise() {
        String token = preferenceService.getToken();
        String resultat = null;

        if (token != null && !token.trim().isEmpty()) {
            resultat = token.trim();
        }

        return resultat;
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
        String url = preferenceService.getUrlCourante();
        return (url != null && !url.trim().isEmpty()) ? url.trim() : null;
    }
}