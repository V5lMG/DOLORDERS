/*
 * Pas de copyright ni de droit d'auteur           09/02/2026
 * DateUtilitaireTest.java
 */
package fr.dolorders.utilitaire;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import java.util.regex.Pattern;

/**
 * Classe de tests unitaires pour la classe DateUtilitaire.
 * Vérifie la génération des dates et la transformation entre les formats.
 *
 * @author Valentin Munier-Génie
 */
public class DateUtilitaireTest {

    /** Expression régulière pour le format Dolibarr (yyyy-MM-dd HH:mm:ss). */
    private static final String REGEX_DOLIBARR = "^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}$";

    /** Expression régulière pour le format Simple (dd/MM/yyyy HH:mm). */
    private static final String REGEX_SIMPLE = "^\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}$";

    /**
     * Vérifie que getMaintenantDate respecte le format backend de Dolibarr.
     */
    @Test
    public void getMaintenantDate_RespecteFormatBackend() {
        String date = DateUtilitaire.getMaintenantDate();
        assertNotNull(date);
        assertTrue("Le format Dolibarr doit être yyyy-MM-dd HH:mm:ss",
                Pattern.matches(REGEX_DOLIBARR, date));
    }

    /**
     * Vérifie la conversion d'une date de stockage vers le format d'affichage.
     */
    @Test
    public void formaterDatePourAffichage_TransformeCorrectement() {
        String dateStockage = "2026-02-09 13:45:00";
        String attendu = "09/02/2026 13:45";

        String resultat = DateUtilitaire.formaterDatePourAffichage(dateStockage);

        assertEquals("La date doit être convertie au format dd/MM/yyyy HH:mm", attendu, resultat);
        assertTrue("Le format doit correspondre à la regex simple", Pattern.matches(REGEX_SIMPLE, resultat));
    }

    /**
     * Vérifie le comportement avec une entrée vide ou nulle.
     */
    @Test
    public void formaterDatePourAffichage_GereEntreeVide() {
        assertEquals("", DateUtilitaire.formaterDatePourAffichage(""));
        assertEquals("", DateUtilitaire.formaterDatePourAffichage(null));
    }

    /**
     * Vérifie que la date temporaire reste immuable et correcte.
     */
    @Test
    public void getDateTemporaire_ValeurFixe() {
        assertEquals("1001-01-01 00:00:00", DateUtilitaire.getDateTemporaire());
    }
}