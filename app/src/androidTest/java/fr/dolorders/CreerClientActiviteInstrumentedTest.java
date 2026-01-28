/*
 * CreerClientActiviteInstrumentedTest.java             20/01/2026
 * Pas de copyright, ni de droit d'auteur
 */
package fr.dolorders;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.hamcrest.Matchers;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.lang.reflect.Field;

import fr.dolorders.controleur.CreerClientActivite;
import fr.dolorders.modele.stockage.ClientStockage;

/**
 * Cas testés :
 * - Soumission du formulaire avec champs obligatoires manquants (nom, adresse, ville, code postal)
 * - Soumission du formulaire avec code postal invalide (vide ou différent de 5 chiffres)
 * - Soumission du formulaire avec numéro de téléphone invalide
 *   - téléphone vide
 *   - téléphone ne contenant pas 10 chiffres
 *   - téléphone ne commençant pas par 0
 * - Soumission du formulaire avec adresse e-mail invalide
 *   - e-mail vide
 *   - e-mail sans arobase (@)
 *   - e-mail avec arobase mal positionnée
 *   - e-mail avec domaine invalide
 * - Ajout d’un client valide
 * - Tentative d’ajout d’un client déjà existant (doublon)
 * - Erreur lors de la sauvegarde en stockage local (IOException)
 *
 * @author Valentin Munier-Génie
 */
@RunWith(AndroidJUnit4.class)
public class CreerClientActiviteInstrumentedTest {

    /** Mock du service de stockage des clients */
    private ClientStockage mockStockage;
    /** Scénario de test de l’activité CreerClientActivite */
    protected ActivityScenario<CreerClientActivite> scenario;

    /**
     * Initialisation du scénario de test et injection d’un stockage avec des mocks
     */
    @Before
    public void setUp() {
        // 1) Mock pour le stockage
        mockStockage = mock(ClientStockage.class);

        // 2) Comportements par défaut : pas doublon, ajout OK
        try {
            doReturn(false).when(mockStockage).clientExisteDeja(any());
            doNothing().when(mockStockage).ajouterDansLocal(any());
        } catch (Exception e) {
            // Mockito peut lever des exceptions de config si signatures mismatch
            throw new RuntimeException(e);
        }

        // 3) Lancement activité + injection du mock
        scenario = ActivityScenario.launch(CreerClientActivite.class);
        scenario.onActivity(activity ->
                injecterMockStockage(activity, mockStockage));
    }

    /**
     * Fermeture du scénario
     */
    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
    }

    /**
     * Vérifie qu’un formulaire vide déclenche une erreur globale
     */
    @Test
    public void formulaireIncomplet_afficheErreurGlobale() {
        // Action : clique direct sans remplir
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : bandeau visible + texte erreur_formulaire
        onView(withId(R.id.bandeau_info))
                .check(matches(withEffectiveVisibility(ViewMatchers.Visibility.VISIBLE)));
        onView(withId(R.id.texte_bandeau_info))
                .check(matches(withText(R.string.erreur_formulaire)));
    }

    /**
     * Vérifie qu’un client valide est ajouté et qu’un message de succès est affiché
     */
    @Test
    public void ajoutClient_valide_afficheSucces() {
        // Préparation : stockage = pas doublon + ajout OK
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "0612345678",
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : bandeau visible + message contient le nom
        onView(withId(R.id.bandeau_info))
                .check(matches(withEffectiveVisibility(ViewMatchers.Visibility.VISIBLE)));
        onView(withId(R.id.texte_bandeau_info))
                .check(matches(withText(Matchers.containsString("Dupont"))));
    }

    /**
     * Vérifie qu’un client déjà existant déclenche une erreur globale
     */
    @Test
    public void ajoutClient_doublon_afficheErreurClientDejaExistant() throws Exception {
        // Préparation : doublon
        doReturn(true).when(mockStockage).clientExisteDeja(any());
        remplirFormulaireValide(
                "Martin",
                "1 avenue Albi",
                "Albi",
                "81000",
                "0611111111",
                "martin@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif
        onView(withId(R.id.bandeau_info))
                .check(matches(withEffectiveVisibility(ViewMatchers.Visibility.VISIBLE)));
        onView(withId(R.id.texte_bandeau_info))
                .check(matches(withText(R.string.erreur_client_deja_existant)));
    }

    /**
     * Vérifie qu’une exception lors de la sauvegarde affiche une erreur globale
     */
    @Test
    public void exceptionStockage_afficheErreurSauvegarde() throws Exception {
        // Préparation : le stockage lève une IOException lors de l’ajout
        doReturn(false).when(mockStockage).clientExisteDeja(any());
        doThrow(new IOException("boom")).when(mockStockage).ajouterDansLocal(any());
        remplirFormulaireValide(
                "Durand",
                "2 rue de Rodez",
                "Rodez",
                "69000",
                "0612345678",
                "durand@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif
        onView(withId(R.id.bandeau_info))
                .check(matches(withEffectiveVisibility(ViewMatchers.Visibility.VISIBLE)));
        onView(withId(R.id.texte_bandeau_info))
                .check(matches(withText(R.string.erreur_sauvegarde)));
    }

    /**
     * Vérifie qu’un nom vide déclenche une erreur
     * sur le champ Nom + une erreur globale
     */
    @Test
    public void nomVide_afficheErreurChampEtErreurGlobale() {
        // Préparation : nom vide
        remplirFormulaireValide(
                "",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "0612345678",
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_nom_client))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_nom_obligatoire)))
                );
    }

    /**
     * Vérifie qu’une adresse vide déclenche une erreur
     * sur le champ Adresse + une erreur globale
     */
    @Test
    public void adresseVide_afficheErreurChampEtErreurGlobale() {
        // Préparation : adresse vide
        remplirFormulaireValide(
                "Dupont",
                "",
                "Toulouse",
                "31000",
                "0612345678",
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire)));

        // Vérif : erreur champ
        onView(withId(R.id.champ_adresse))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_adresse_obligatoire)))
                );
    }

    /**
     * Vérifie qu’une ville vide déclenche une erreur
     * sur le champ Ville + une erreur globale
     */
    @Test
    public void villeVide_afficheErreurChampEtErreurGlobale() {
        // Préparation : ville vide
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "",
                "31000",
                "0612345678",
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_ville))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_ville_obligatoire)))
                );
    }

    /**
     * Vérifie qu’un code postal vide déclenche une erreur
     * sur le champ Code postal + une erreur globale
     */
    @Test
    public void codePostalVide_afficheErreurChampEtErreurGlobale() {
        // Préparation : code postal vide
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "",
                "0612345678",
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_code_postal))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_code_postal_obligatoire)))
                );
    }

    /**
     * Vérifie qu’un code postal non conforme (≠ 5 chiffres)
     * déclenche une erreur sur le champ Code postal + une erreur globale
     */
    @Test
    public void codePostalNonConforme_afficheErreurChampEtErreurGlobale() {
        // Préparation : code postal invalide
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31A0", // invalide
                "0612345678",
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_code_postal))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_code_postal_5_chiffres)))
                );
    }

    /**
     * Vérifie qu’un téléphone vide déclenche une erreur
     * sur le champ Téléphone + une erreur globale
     */
    @Test
    public void telephoneVide_afficheErreurChampEtErreurGlobale() {
        // Préparation : téléphone vide
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "",
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_telephone))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_telephone_obligatoire)))
                );
    }

    /**
     * Vérifie qu’un téléphone de moins de 10 chiffres déclenche une erreur
     * sur le champ Téléphone + une erreur globale
     */
    @Test
    public void telephoneMoinsDe10Chiffres_afficheErreurChampEtErreurGlobale() {
        // Préparation : téléphone trop court
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "061234567", // 9 chiffres
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_telephone))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_telephone_10_chiffres)))
                );
    }

    /**
     * Vérifie qu’un téléphone ne commençant pas par 0 déclenche une erreur
     * sur le champ Téléphone + une erreur globale
     */
    @Test
    public void telephoneNeCommencePasPar0_afficheErreurChampEtErreurGlobale() {
        // Préparation : téléphone ne commence pas par 0
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "1612345678",
                "dupont@gmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(matches(
                withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_telephone))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_telephone_commence_par_0)))
                );
    }

    /**
     * Vérifie qu’un e-mail vide déclenche une erreur
     * sur le champ Mail + une erreur globale
     */
    @Test
    public void mailVide_afficheErreurChampEtErreurGlobale() {
        // Préparation : mail vide
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "0612345678",
                ""
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info))
                .check(matches(withText(R.string.erreur_formulaire)));

        // Vérif : erreur champ
        onView(withId(R.id.champ_mail))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_mail_obligatoire)))
                );
    }

    /**
     * Vérifie qu’un e-mail sans arobase déclenche une erreur
     * sur le champ Mail + une erreur globale
     */
    @Test
    public void mailSansArobase_afficheErreurChampEtErreurGlobale() {
        // Préparation : mail sans @
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "0612345678",
                "dupontgmail.com"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_mail))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_mail_sans_arobase)))
                );
    }

    /**
     * Vérifie qu’un e-mail avec arobase mal placée déclenche une erreur sur
     * le champ Mail + une erreur globale
     */
    @Test
    public void mailArobaseMalPlacee_afficheErreurChampEtErreurGlobale() {
        // Préparation : arobase mal placée (ex : commence par @)
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "0612345678",
                "@domaine.fr"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_mail))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_mail_arobase_position)))
                );
    }

    /**
     * Vérifie qu’un e-mail avec domaine invalide déclenche une erreur
     * sur le champ Mail + une erreur globale
     */
    @Test
    public void mailDomaineInvalide_afficheErreurChampEtErreurGlobale() {
        // Préparation : domaine invalide (ex : pas de .fr/.com)
        remplirFormulaireValide(
                "Dupont",
                "10 rue du Test",
                "Toulouse",
                "31000",
                "0612345678",
                "dupont@domaine"
        );

        // Action
        onView(withId(R.id.bouton_sauvegarder_client)).perform(click());

        // Vérif : erreur globale
        onView(withId(R.id.texte_bandeau_info)).check(
                matches(withText(R.string.erreur_formulaire))
        );

        // Vérif : erreur champ
        onView(withId(R.id.champ_mail))
                .check(matches(ViewMatchers.hasErrorText(
                        getStringRes(R.string.erreur_mail_domaine_invalide)))
                );
    }

    /**
     * Récupère une ressource String depuis le contexte d’instrumentation
     */
    private String getStringRes(int resId) {
        return androidx.test.platform.app.InstrumentationRegistry
                .getInstrumentation()
                .getTargetContext()
                .getString(resId);
    }

    /**
     * Remplit le formulaire avec des valeurs valides
     */
    private void remplirFormulaireValide(String nom,
                                         String adresse,
                                         String ville,
                                         String codePostal,
                                         String telephone,
                                         String mail) {
        onView(withId(R.id.champ_nom_client)).perform(replaceText(nom), closeSoftKeyboard());
        onView(withId(R.id.champ_adresse)).perform(replaceText(adresse), closeSoftKeyboard());
        onView(withId(R.id.champ_ville)).perform(replaceText(ville), closeSoftKeyboard());
        onView(withId(R.id.champ_code_postal)).perform(replaceText(codePostal), closeSoftKeyboard());
        onView(withId(R.id.champ_telephone)).perform(replaceText(telephone), closeSoftKeyboard());
        onView(withId(R.id.champ_mail)).perform(replaceText(mail), closeSoftKeyboard());
    }

    /**
     * Injection du mock dans le champ privé "clientStockage" de CreerClientActivite
     */
    private void injecterMockStockage(CreerClientActivite activity, ClientStockage mock) {
        try {
            Field f = CreerClientActivite.class.getDeclaredField("clientStockage");
            f.setAccessible(true);
            f.set(activity, mock);
        } catch (Exception e) {
            throw new RuntimeException("Impossible d'injecter le mock ClientStockage", e);
        }
    }
}