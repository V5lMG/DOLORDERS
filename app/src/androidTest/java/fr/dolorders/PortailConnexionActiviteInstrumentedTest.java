package fr.dolorders;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.intent.Intents.intended;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.intent.Intents;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import fr.dolorders.controleur.AccueilActivite;
import fr.dolorders.controleur.PortailConnexionActivite;
import fr.dolorders.modele.Api;
import fr.dolorders.modele.Utilisateur;

@RunWith(AndroidJUnit4.class)
public class PortailConnexionActiviteInstrumentedTest {

    private Api mockApi;
    private ActivityScenario<PortailConnexionActivite> scenario;

    @Before
    public void setUp() {
        // 1. On initialise l'écoute des changements d'écran (Intents)
        Intents.init();

        // 2. On crée une fausse API (le Mock)
        mockApi = mock(Api.class);

        // 3. On définit le comportement de la fausse API :
        // "Quand on appelle login(), réponds immédiatement SUCCÈS avec un faux utilisateur"
        doAnswer(invocation -> {
            // On récupère le listener (c'est le 4ème argument de la méthode login)
            Api.ConnexionListener listener = invocation.getArgument(3);

            // On crée un utilisateur bidon pour le passer à la suite
            Utilisateur fakeUser = new Utilisateur();
            // (Assure-toi que Utilisateur a un constructeur vide ou modifie ici selon ton code)

            // On déclenche le succès !
            listener.onResultat(true, fakeUser, "Connexion Mockée OK");
            return null;
        }).when(mockApi).seConnecter(anyString(), anyString(), anyString(), any());

        // 4. On lance l'activité et on lui injecte notre fausse API
        scenario = ActivityScenario.launch(PortailConnexionActivite.class);
        scenario.onActivity(activity -> {
            activity.setApi(mockApi); // C'est ici que la magie opère grâce à ton setter !
        });
    }

    @After
    public void tearDown() {
        // Nettoyage à la fin du test
        Intents.release();
        if (scenario != null) {
            scenario.close();
        }
    }

    @Test
    public void testConnexionReussie_OuvreAccueil() {
        // --- ACTION UTILISATEUR ---

        // 1. Remplir l'URL
        onView(withId(R.id.autoCompleteApiUrl))
                .perform(replaceText("http://mon-dolibarr.com"), closeSoftKeyboard());

        // 2. Remplir le Login
        onView(withId(R.id.inputIdentifiant))
                .perform(replaceText("admin"), closeSoftKeyboard());

        // 3. Remplir le Mot de passe
        onView(withId(R.id.inputPassword))
                .perform(replaceText("password"), closeSoftKeyboard());

        // 4. Cliquer sur le bouton (ATTENTION : Il faut que ton bouton ait un ID dans le XML !)
        // Si ton bouton n'a pas d'ID, ajoute android:id="@+id/btnConnexion" dans ton fichier layout xml
        onView(withId(R.id.btn_login)).perform(click());

        // --- VÉRIFICATION ---

        // On vérifie qu'Android a bien essayé d'ouvrir "AccueilActivite"
        intended(hasComponent(AccueilActivite.class.getName()));
    }
}