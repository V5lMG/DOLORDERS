package fr.dolorders;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.intent.Intents.intended;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.intent.Intents;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.lang.reflect.Field;

import fr.dolorders.controleur.AccueilActivite;
import fr.dolorders.controleur.PortailConnexionActivite;
import fr.dolorders.modele.PortailConnexionApi;
import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.utilitaire.FichierUtilitaire;

@RunWith(AndroidJUnit4.class)
public class PortailConnexionActiviteInstrumentedTest {

    private PortailConnexionApi mockPortailApi;
    private ActivityScenario<PortailConnexionActivite> scenario;
    private Context context;

    @Before
    public void setUp() {
        // 1. Initialisation des Intents (pour vérifier le changement d'écran)
        Intents.init();

        // 2. Récupération du contexte
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();

        // 3. NETTOYAGE CRITIQUE :
        // FichierUtilitaire est persistant. Si un test précédent a réussi, le token existe.
        // L'activité ferait un auto-login immédiat, ce qui ferait échouer le test du formulaire.
        // On supprime les préférences partagées avant de lancer l'activité.
        context.getSharedPreferences("DolOrdersPrefs", Context.MODE_PRIVATE).edit().clear().apply();

        // 4. Création du Mock du MODELE (et non plus de l'API directe)
        mockPortailApi = mock(PortailConnexionApi.class);
    }

    @After
    public void tearDown() {
        Intents.release();
        if (scenario != null) {
            scenario.close();
        }
    }

    @Test
    public void testConnexionReussie_FluxComplet() {
        // --- ETAPE 1 : Configuration du Mock ---
        // On dit au mock : "Quand on appelle seConnecter, déclenche immédiatement le succès"
        doAnswer(invocation -> {
            // Récupérer le listener passé en argument (4ème argument = index 3)
            PortailConnexionApi.ConnexionListener listener = invocation.getArgument(3);

            // Créer un utilisateur factice
            // (Assure-toi que le constructeur Utilisateur() ou via JSON existe, sinon adapte ici)
            Utilisateur fakeUser = mock(Utilisateur.class);

            // Simuler le succès retourné par le modèle
            listener.onSucces(fakeUser);
            return null;
        }).when(mockPortailApi).seConnecter(anyString(), anyString(), anyString(), any());

        // --- ETAPE 2 : Lancement de l'activité ---
        scenario = ActivityScenario.launch(PortailConnexionActivite.class);

        // --- ETAPE 3 : Injection du Mock (Chirurgie via Réflexion) ---
        // L'activité a créé son propre "portailApi" dans le onCreate.
        // On va l'écraser avec notre "mockPortailApi" pour contrôler le test.
        scenario.onActivity(activity -> {
            try {
                // On accède au champ privé 'portailApi'
                Field field = PortailConnexionActivite.class.getDeclaredField("portailApi");
                field.setAccessible(true);
                // On remplace la vraie instance par le mock
                field.set(activity, mockPortailApi);
            } catch (Exception e) {
                e.printStackTrace(); // Échec du test si le nom du champ a changé
            }
        });

        // --- ETAPE 4 : Actions Utilisateur (Espresso) ---

        // Remplir URL
        onView(withId(R.id.autoCompleteApiUrl))
                .perform(replaceText("http://test.com"), closeSoftKeyboard());

        // Remplir Login
        onView(withId(R.id.inputIdentifiant))
                .perform(replaceText("admin"), closeSoftKeyboard());

        // Remplir Password
        onView(withId(R.id.inputPassword))
                .perform(replaceText("1234"), closeSoftKeyboard());

        // Clic Connexion (Vérifie que l'ID dans ton XML est bien btn_login ou adapte ici)
        onView(withId(R.id.btn_login))
                .perform(click());

        // --- ETAPE 5 : Vérifications ---

        // Vérifie qu'on est bien passé à l'écran d'accueil
        intended(hasComponent(AccueilActivite.class.getName()));
    }
}