/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * DateUtilitaire.java
 */
package fr.dolorders.utilitaire;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utilitaire de gestion des dates pour Dolibarr.
 *
 * @author Valentin Munier-Génie
 */
public final class DateUtilitaire {

    /** Format standard Dolibarr / MySQL. */
    private static final String PATTERN_BD = "yyyy-MM-dd HH:mm:ss";

    /** Format simplifie pour l'affichage utilisateur. */
    private static final String PATTERN_DISPLAY = "dd/MM/yyyy HH:mm";

    /** Format court pour l'affichage (Date seule). */
    private static final String PATTERN_DATE = "dd/MM/yyyy";

    /**
     * Constructeur prive pour empecher l'instanciation.
     */
    private DateUtilitaire() {
    }

    /**
     * Retourne la date actuelle en UTC.
     *
     * @return String ex: "2026-02-10 13:26:00"
     */
    public static String getMaintenantDate() {
        return DateTimeFormatter.ofPattern(PATTERN_BD)
                .withZone(ZoneOffset.UTC)
                .format(Instant.now());
    }

    /**
     * Convertit une date brute UTC vers le format lisible (Heure Paris).
     *
     * @param dateStockage Date source UTC
     * @return Date formatee lisible
     */
    public static String formaterDatePourAffichage(String dateStockage) {
        return formater(dateStockage, PATTERN_DISPLAY);
    }

    /**
     * Convertit une date brute UTC vers le format court (Heure Paris).
     *
     * @param dateStockage Date source UTC
     * @return Date seule formatee
     */
    public static String formaterDatePourAffichageDateSeule(String dateStockage) {
        return formater(dateStockage, PATTERN_DATE);
    }

    /**
     * Methode interne gérant la conversion de fuseau horaire et le formatage.
     *
     * @param dateStockage Date brute
     * @param patternSortie Format de destination
     * @return Chaine formatee ou valeur d'origine en cas d'erreur
     */
    private static String formater(String dateStockage, String patternSortie) {
        String resultat = "";

        if (dateStockage != null && !dateStockage.isEmpty()) {
            try {
                DateTimeFormatter dbFmt = DateTimeFormatter.ofPattern(PATTERN_BD);
                DateTimeFormatter outFmt = DateTimeFormatter.ofPattern(patternSortie);

                LocalDateTime ldt = LocalDateTime.parse(dateStockage, dbFmt);
                ZonedDateTime utcDt = ldt.atZone(ZoneOffset.UTC);

                ZoneId parisZone = ZoneId.of("Europe/Paris");
                ZonedDateTime parisDt = utcDt.withZoneSameInstant(parisZone);

                resultat = parisDt.format(outFmt);
            } catch (Exception e) {
                resultat = dateStockage;
            }
        }

        return resultat;
    }
}