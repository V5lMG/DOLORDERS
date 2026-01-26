/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * DateUtilitaireTest.java
 */
package fr.dolorders;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.regex.Pattern;

import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Classe de tests unitaires pour la classe DateUtilitaire.
 * Vérifie que les dates générées respectent strictement
 * le format attendu par l'API Dolibarr (yyyy-MM-dd HH:mm:ss).
 * @author Valentin Munier-Génie
 */
public class DateUtilitaireTest {

    /** Expression régulière validant le format yyyy-MM-dd HH:mm:ss. */
    private static final String REGEX_FORMAT_DATE = "^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}$";

    /**
     * Vérifie que la méthode getMaintenantDate retourne une chaîne non nulle
     * et respecte le format standard (année-mois-jour heure:minute:seconde).
     */
    @Test
    public void getMaintenantDate_RespecteFormatAttendu() {
        String dateActuelle = DateUtilitaire.getMaintenantDate();

        assertNotNull(dateActuelle);
        assertTrue(Pattern.matches(REGEX_FORMAT_DATE, dateActuelle));
    }

    /**
     * Vérifie que la date temporaire correspond exactement
     * à la valeur par défaut attendue (01/01/1001 00:00:00).
     */
    @Test
    public void getDateTemporaire_ValeurFixe() {
        String dateTemp = DateUtilitaire.getDateTemporaire();

        // Le format attendu est yyyy-MM-dd HH:mm:ss
        assertEquals("1001-01-01 00:00:00", dateTemp);
    }
}