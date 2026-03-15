/*
 * Pas de copyright ni de droit d'auteur           09/02/2026
 * DateUtilitaireTest.java
 */
package fr.dolorders.utilitaire;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/**
 * Classe de tests unitaires pour DateUtilitaire.
 * @author Valentin Munier-Génie
 */
public class DateUtilitaireTest {

    private static final String REGEX_DOLIBARR = "^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}$";

    // =========================================================================
    // TESTS : getMaintenantDate()
    // =========================================================================

    /**
     * Vérifie le format et s'assure que l'heure est bien en UTC (GMT 0).
     */
    @Test
    public void getMaintenantDate_RespecteFormatEtUTC() {
        String dateProduite = DateUtilitaire.getMaintenantDate();

        // Calcul manuel de l'UTC actuel pour comparaison (sans les secondes pour éviter un fail au changement de seconde)
        String dateAttendueUTC = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                .withZone(ZoneOffset.UTC)
                .format(Instant.now());

        assertNotNull(dateProduite);
        assertTrue("Format incorrect", Pattern.matches(REGEX_DOLIBARR, dateProduite));
        assertTrue("La date produite n'est pas en UTC", dateProduite.contains(dateAttendueUTC));
    }

    // =========================================================================
    // TESTS : formaterDatePourAffichage()
    // =========================================================================

    @Test
    public void formaterDatePourAffichage_ConvertitUtcVersParis() {
        // 13:45 UTC doit devenir 14:45 à Paris (en hiver)
        String dateUtc = "2026-02-09 13:45:00";
        String attendu = "09/02/2026 14:45";

        String resultat = DateUtilitaire.formaterDatePourAffichage(dateUtc);

        assertEquals("La date doit être convertie de UTC vers Europe/Paris", attendu, resultat);
    }

    @Test
    public void formaterDatePourAffichage_GereHeureEte() {
        // En juillet, le décalage est de +2h
        String dateUtcEte = "2026-07-09 13:45:00";
        String attendu = "09/07/2026 15:45";

        String resultat = DateUtilitaire.formaterDatePourAffichage(dateUtcEte);

        assertEquals("La conversion doit gérer l'heure d'été (+2h)", attendu, resultat);
    }

    // =========================================================================
    // TESTS : formaterDatePourAffichageDateSeule()
    // =========================================================================

    @Test
    public void formaterDatePourAffichageDateSeule_ConvertitCorrectement() {
        String dateUtc = "2026-02-10 13:26:00";
        String attendu = "10/02/2026";

        String resultat = DateUtilitaire.formaterDatePourAffichageDateSeule(dateUtc);

        assertEquals("Doit retourner uniquement la date formattée", attendu, resultat);
    }

    @Test
    public void formaterDatePourAffichageDateSeule_GereChangementJourAvecDecalage() {
        // Le 09/02 à 23h30 UTC correspond au 10/02 à 00h30 à Paris
        String dateUtcNuit = "2026-02-09 23:30:00";
        String attendu = "10/02/2026";

        String resultat = DateUtilitaire.formaterDatePourAffichageDateSeule(dateUtcNuit);

        assertEquals("Le décalage horaire doit faire passer la date au jour suivant si nécessaire", attendu, resultat);
    }

    // =========================================================================
    // TESTS : Gestion des erreurs (Bloc catch & conditions null/empty)
    // =========================================================================

    @Test
    public void formaterDate_RetourneVideSiNull() {
        String resultat = DateUtilitaire.formaterDatePourAffichage(null);
        assertEquals("Une date null doit retourner une chaîne vide", "", resultat);
    }

    @Test
    public void formaterDate_RetourneVideSiVide() {
        String resultat = DateUtilitaire.formaterDatePourAffichage("");
        assertEquals("Une chaîne vide doit retourner une chaîne vide", "", resultat);
    }

    @Test
    public void formaterDate_RetourneValeurInitialeSiFormatInvalide() {
        String dateInvalide = "Ceci n'est pas une date";

        // Cela va déclencher le bloc catch()
        String resultat = DateUtilitaire.formaterDatePourAffichage(dateInvalide);

        assertEquals("En cas d'exception, on doit récupérer la chaîne d'origine non modifiée", dateInvalide, resultat);
    }
}