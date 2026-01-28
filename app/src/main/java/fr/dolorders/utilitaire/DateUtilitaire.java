/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * DateUtilitaire.java
 */
package fr.dolorders.utilitaire;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utilitaire de gestion des dates.
 * Fournit des méthodes pour générer des dates
 * formatées selon le format attendu par Dolibarr.
 *
 * @author Valentin Munier-Génie
 */
public final class DateUtilitaire {

    /** Formatteur thread-safe pour le format Dolibarr (yyyy-MM-dd HH:mm:ss). */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Constructeur privé pour empêcher l'instanciation.
     */
    private DateUtilitaire() {
    }

    /**
     * Retourne la date et l'heure actuelles formatées.
     * Utilise ZonedDateTime pour récupérer l'heure local
     * francaise et l'applique au formatteur défini.
     *
     * @return date courante formatée (ex: 2025-12-04 14:30:00)
     */
    public static String getMaintenantDate() {
        return ZonedDateTime.now(ZoneId.of("Europe/Paris"))
                            .format(FORMATTER);
    }

    /**
     * Retourne une date temporaire par défaut.
     * Cette date est fixée au 01/01/1001 00:00:00.
     *
     * @return date temporaire formatée
     */
    public static String getDateTemporaire() {
        return "1001-01-01 00:00:00";
    }
}
