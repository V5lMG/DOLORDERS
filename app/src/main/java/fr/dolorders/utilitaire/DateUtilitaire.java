/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * DateUtilitaire.java
 */
package fr.dolorders.utilitaire;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Utilitaire de gestion des dates.
 * Fournit des méthodes pour générer des dates
 * formatées selon le format attendu par Dolibarr.
 *
 * @author Valentin Munier-Génie
 */
public final class DateUtilitaire {

    /** Format de date/heure utilisé par Dolibarr. */
    private static final String FORMAT_DOL_DATETIME = "yyyy-MM-dd HH:mm:ss";

    /**
     * Constructeur privé pour empêcher l'instanciation.
     */
    private DateUtilitaire() {
    }

    /**
     * Retourne la date et l'heure actuelles.
     * La date est formatée selon le format
     * "yyyy-MM-dd HH:mm:ss".
     *
     * @return date courante formatée
     */
    public static String getMaintenantDate() {
        SimpleDateFormat sdf = new SimpleDateFormat(
                FORMAT_DOL_DATETIME, Locale.ROOT
        );
        return sdf.format(new Date());
    }

    /**
     * Retourne une date temporaire par défaut.
     * Cette date correspond au
     * 01/01/1001 00:00:00 et est utilisée
     * comme valeur neutre ou non définie.
     *
     * @return date temporaire formatée
     */
    public static String getDateTemporaire() {
        SimpleDateFormat sdf = new SimpleDateFormat(
                FORMAT_DOL_DATETIME, Locale.ROOT
        );
        return sdf.format(
                new Date(-30610224000000L)
        );
    }
}
