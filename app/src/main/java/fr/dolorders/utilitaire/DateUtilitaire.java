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
 * Utilitaire de gestion des dates.
 * Fournit des méthodes pour générer des dates
 * formatées selon le format attendu par Dolibarr.
 *
 * @author Valentin Munier-Génie
 */
public final class DateUtilitaire {

    /** Format standard Dolibarr / MySQL. */
    private static final String PATTERN_BD = "yyyy-MM-dd HH:mm:ss";

    /** Format simplifié pour l'affichage utilisateur. */
    private static final String PATTERN_DISPLAY = "dd/MM/yyyy HH:mm";

    /** Format court pour l'affichage (Date seule). */
    private static final String PATTERN_DATE = "dd/MM/yyyy";

    /**
     * Constructeur privé pour empêcher l'instanciation.
     */
    private DateUtilitaire() {
    }

    /**
     * Retourne la date actuelle en UTC.
     * Indispensable pour éviter le décalage de +1h sur les serveurs O2Switch/OVH.
     *
     * @return String ex: "2026-02-10 13:26:00" (Heure de Londres/UTC)
     */
    public static String getMaintenantDate() {
        return DateTimeFormatter.ofPattern(PATTERN_BD)
                                .withZone(ZoneOffset.UTC)
                                .format(Instant.now());
    }

    /**
     * Convertit une date au format BD vers un timestamp Unix (secondes).
     * @param dateStockage date au format yyyy-MM-dd HH:mm:ss
     * @return timestamp en secondes
     */
    public static long convertirDatePourIso8601(String dateStockage) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(PATTERN_BD);
            LocalDateTime localDateTime = LocalDateTime.parse(dateStockage, formatter);
            return localDateTime.toEpochSecond(ZoneOffset.UTC);
        } catch (Exception e) {
            return Instant.now().getEpochSecond();
        }
    }

    /**
     * Convertit une date brute UTC de la base vers le format lisible en heure de Paris.
     */
    public static String formaterDatePourAffichage(String dateStockage) {
        return formater(dateStockage, PATTERN_DISPLAY);
    }

    /**
     * Convertit une date brute UTC vers le format court (Date seule) en heure de Paris.
     */
    public static String formaterDatePourAffichageDateSeule(String dateStockage) {
        return formater(dateStockage, PATTERN_DATE);
    }

    /**
     * Méthode interne pour éviter la duplication de code.
     */
    private static String formater(String dateStockage, String patternSortie) {
        if (dateStockage == null || dateStockage.isEmpty()) return "";
        try {
            DateTimeFormatter dbFormatter = DateTimeFormatter.ofPattern(PATTERN_BD);
            DateTimeFormatter displayFormatter = DateTimeFormatter.ofPattern(patternSortie);

            LocalDateTime localDateTime = LocalDateTime.parse(dateStockage, dbFormatter);
            ZonedDateTime utcDateTime = localDateTime.atZone(ZoneOffset.UTC);
            ZonedDateTime parisDateTime = utcDateTime.withZoneSameInstant(ZoneId.of("Europe/Paris"));

            return parisDateTime.format(displayFormatter);
        } catch (Exception e) {
            return dateStockage;
        }
    }
}