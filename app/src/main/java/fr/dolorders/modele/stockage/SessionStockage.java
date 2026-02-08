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

import fr.dolorders.modele.service.FichierService;

/**
 * Accès à la persistance de la session applicative.
 * Cette classe agit comme une façade métier (Domain Service).
 * Elle valide les données (trim, null check) avant de déléguer
 * le stockage physique au FichierService.
 *
 * @author Valentin Munier-Génie
 * @author Erwan Thierry
 */
public class SessionStockage {

    /** Service technique gérant les fichiers et préférences. */
    private final FichierService fichierService;

    /**
     * Construit le stockage de session.
     *
     * @param contexte contexte Android
     */
    public SessionStockage(Context contexte) {
        this.fichierService = new FichierService(contexte);
    }

    /**
     * Sauvegarde l'URL courante et l'ajoute à l'historique.
     *
     * @param url URL à sauvegarder
     */
    public void sauvegarderUrlEtHistorique(String url) {
        boolean valide = (url != null && !url.trim().isEmpty());

        if (valide) {
            fichierService.sauvegarderUrlEtHistorique(url.trim());
        }
    }

    /**
     * Retourne l'historique des URLs sous forme de Set.
     *
     * @return ensemble d'URLs, jamais null
     */
    public Set<String> lireHistoriqueUrlsSet() {
        Set<String> resultat = fichierService.getHistoriqueUrls();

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
     * Le chiffrement est géré automatiquement par le FichierService.
     *
     * @param token token en clair à stocker
     */
    public void sauvegarderTokenSecurise(String token) {
        boolean valide = (token != null && !token.trim().isEmpty());

        if (valide) {
            fichierService.sauvegarderToken(token.trim());
        }
    }

    /**
     * Récupère le token sécurisé.
     * Le déchiffrement est géré automatiquement par le FichierService.
     *
     * @return token en clair valide ou null
     */
    public String recupererTokenSecurise() {
        String token = fichierService.getToken();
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
        String url = fichierService.getUrlCourante();
        return (url != null && !url.trim().isEmpty()) ? url.trim() : null;
    }
}