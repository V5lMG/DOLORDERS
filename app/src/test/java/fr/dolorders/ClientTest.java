/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ClientTest.java
 */
package fr.dolorders;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Before;
import org.junit.Test;

import fr.dolorders.modele.entite.Client;

/**
 * Classe de tests unitaires pour le modèle Client.
 * Vérifie le comportement du constructeur, des accesseurs
 * et des règles de validation métier.
 *
 * @author Valentin Munier-Génie
 */
public class ClientTest {

    private Client client;

    /**
     * Initialisation d'une nouvelle instance de Client avant chaque test.
     */
    @Before
    public void setUp() {
        client = new Client();
    }

    /**
     * Vérifie que le constructeur initialise correctement l'ID et les valeurs par défaut.
     */
    @Test
    public void constructeur_InitialisationCorrecte() {
        assertNotNull(client.getId());
        assertNotEquals("", client.getId());
        assertEquals("", client.getNom());
        assertEquals("", client.getAdresse());
        assertEquals("", client.getVille());
        assertEquals("", client.getCodePostal());
        assertEquals("", client.getTelephone());
        assertEquals("", client.getMail());
        assertEquals("", client.getTmsSaisie());
        assertEquals("", client.getTmsRemontee());
        assertEquals(0, client.getMajEffectue());
        assertEquals("", client.getFkUserSaisie());
    }

    /**
     * Vérifie le fonctionnement des getters et setters pour les informations d'identité.
     */
    @Test
    public void accesseurs_IdentiteAndCoordonnees() {
        client.setNom("Dupont");
        client.setAdresse("10 rue de la Paix");
        client.setVille("Paris");
        client.setCodePostal("75000");

        assertEquals("Dupont", client.getNom());
        assertEquals("10 rue de la Paix", client.getAdresse());
        assertEquals("Paris", client.getVille());
        assertEquals("75000", client.getCodePostal());
    }

    /**
     * Vérifie le fonctionnement des getters et setters pour les métadonnées techniques.
     */
    @Test
    public void accesseurs_MetadonneesTechniques() {
        client.setTmsSaisie("2025-12-04 10:00:00");
        client.setTmsRemontee("2025-12-04 12:00:00");
        client.setMajEffectue(1);
        client.setFkUserSaisie("USER_123");

        assertEquals("2025-12-04 10:00:00", client.getTmsSaisie());
        assertEquals("2025-12-04 12:00:00", client.getTmsRemontee());
        assertEquals(1, client.getMajEffectue());
        assertEquals("USER_123", client.getFkUserSaisie());
    }

    /**
     * Teste validerTelephone avec un numéro valide.
     * Attendu : null.
     */
    @Test
    public void validerTelephone_CasNominal() {
        client.setTelephone("0123456789");
        assertNull(client.validerTelephone());
    }

    /**
     * Teste validerTelephone avec une valeur null.
     * Attendu : CODE_TEL_OBLIGATOIRE.
     */
    @Test
    public void validerTelephone_Erreur_Null() {
        client.setTelephone(null);
        assertEquals(Client.CODE_TEL_OBLIGATOIRE, client.validerTelephone());
    }

    /**
     * Teste validerTelephone avec une chaîne vide.
     * Attendu : CODE_TEL_OBLIGATOIRE.
     */
    @Test
    public void validerTelephone_Erreur_Vide() {
        client.setTelephone("");
        assertEquals(Client.CODE_TEL_OBLIGATOIRE, client.validerTelephone());
    }

    /**
     * Teste validerTelephone avec un numéro trop court (limite basse).
     * Attendu : CODE_TEL_10_CHIFFRES.
     */
    @Test
    public void validerTelephone_Erreur_TropCourt() {
        client.setTelephone("012345678");
        assertEquals(Client.CODE_TEL_10_CHIFFRES, client.validerTelephone());
    }

    /**
     * Teste validerTelephone avec un numéro trop long (limite haute).
     * Attendu : CODE_TEL_10_CHIFFRES.
     */
    @Test
    public void validerTelephone_Erreur_TropLong() {
        client.setTelephone("01234567890");
        assertEquals(Client.CODE_TEL_10_CHIFFRES, client.validerTelephone());
    }

    /**
     * Teste validerTelephone avec un numéro ne commençant pas par 0.
     * Attendu : CODE_TEL_COMMENCE_0.
     */
    @Test
    public void validerTelephone_Erreur_FormatPrefixe() {
        client.setTelephone("1123456789");
        assertEquals(Client.CODE_TEL_COMMENCE_0, client.validerTelephone());
    }

    /**
     * Teste validerEmail avec une adresse valide.
     * Attendu : null.
     */
    @Test
    public void validerEmail_CasNominal() {
        client.setMail("contact@domaine.fr");
        assertNull(client.validerEmail());
    }

    /**
     * Teste validerEmail avec une valeur null.
     * Attendu : CODE_MAIL_OBLIGATOIRE.
     */
    @Test
    public void validerEmail_Erreur_Null() {
        client.setMail(null);
        assertEquals(Client.CODE_MAIL_OBLIGATOIRE, client.validerEmail());
    }

    /**
     * Teste validerEmail avec une chaîne vide.
     * Attendu : CODE_MAIL_OBLIGATOIRE.
     */
    @Test
    public void validerEmail_Erreur_Vide() {
        client.setMail("");
        assertEquals(Client.CODE_MAIL_OBLIGATOIRE, client.validerEmail());
    }

    /**
     * Teste validerEmail sans le caractère arobase.
     * Attendu : CODE_MAIL_SANS_AROBASE.
     */
    @Test
    public void validerEmail_Erreur_ManqueArobase() {
        client.setMail("contactdomaine.fr");
        assertEquals(Client.CODE_MAIL_SANS_AROBASE, client.validerEmail());
    }

    /**
     * Teste validerEmail avec l'arobase en première position (limite).
     * Attendu : CODE_MAIL_AROBASE_POSITION.
     */
    @Test
    public void validerEmail_Erreur_ArobaseDebut() {
        client.setMail("@domaine.fr");
        assertEquals(Client.CODE_MAIL_AROBASE_POSITION, client.validerEmail());
    }

    /**
     * Teste validerEmail avec l'arobase en dernière position (limite).
     * Attendu : CODE_MAIL_AROBASE_POSITION.
     */
    @Test
    public void validerEmail_Erreur_ArobaseFin() {
        client.setMail("contact@");
        assertEquals(Client.CODE_MAIL_AROBASE_POSITION, client.validerEmail());
    }

    /**
     * Teste validerEmail avec un domaine ne contenant pas de point.
     * Attendu : CODE_MAIL_DOMAINE_INVALIDE.
     */
    @Test
    public void validerEmail_Erreur_DomaineInvalide() {
        client.setMail("contact@localhost");
        assertEquals(Client.CODE_MAIL_DOMAINE_INVALIDE, client.validerEmail());
    }

    /**
     * Teste validerEmail contenant des espaces.
     * Attendu : CODE_MAIL_FORMAT.
     */
    @Test
    public void validerEmail_Erreur_Espaces() {
        client.setMail("con tact@domaine.fr");
        assertEquals(Client.CODE_MAIL_FORMAT, client.validerEmail());
    }
}