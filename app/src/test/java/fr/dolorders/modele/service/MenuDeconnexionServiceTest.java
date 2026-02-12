/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * MenuDeconnexionServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.Toast;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Tests unitaires purs (JVM) pour MenuDeconnexionService.
 * Scénario :
 * 1. Teste l'attachement du listener.
 * 2. Teste la méthode privée 'deconnecter' via réflexion pour valider :
 * - Le nettoyage via le PreferenceService injecté.
 * - La navigation (Intent) et la fermeture de l'activité.
 */
public class MenuDeconnexionServiceTest {

    @Mock
    private Context context;

    @Mock
    private Activity activity;

    @Mock
    private View anchorView;

    // Le mock qui va remplacer l'instance interne
    @Mock
    private PreferenceService preferenceService;

    // Toast reste statique (Android framework)
    private MockedStatic<Toast> mockedToast;

    private MenuDeconnexionService menuService;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // 1. Prévention du crash lors du 'new PreferenceService(context)'
        when(context.getApplicationContext()).thenReturn(context);

        // 2. Instanciation du service
        menuService = new MenuDeconnexionService(context);

        // 3. Injection du Mock PreferenceService via Réflexion
        // On remplace l'instance réelle créée dans le constructeur par notre Mock
        injecterChampPrive("preferenceService", preferenceService);

        // 4. Configuration du Mock Toast
        mockedToast = Mockito.mockStatic(Toast.class);
        Toast mockToast = mock(Toast.class);
        mockedToast.when(() -> Toast.makeText(any(), anyInt(), anyInt())).thenReturn(mockToast);
    }

    @After
    public void tearDown() {
        if (mockedToast != null) mockedToast.close();
    }

    /**
     * Teste que la méthode attacherMenuUtilisateur ajoute bien un OnClickListener.
     */
    @Test
    public void attacherMenuUtilisateur_DefinitLeListenerSurLaVue() {
        menuService.attacherMenuUtilisateur(activity, anchorView);

        // Vérifie simplement que le listener est posé.
        // On ne clique pas pour éviter d'instancier PopupMenu (qui crasherait sans Robolectric).
        verify(anchorView).setOnClickListener(any(View.OnClickListener.class));
    }

    /**
     * Teste la logique de déconnexion (Méthode privée).
     * Vérifie le nettoyage des données via l'instance de PreferenceService.
     */
    @Test
    public void deconnecter_LogiqueMetier_NettoieEtRedirige() throws Exception {
        // On intercepte la création de l'Intent
        try (MockedConstruction<Intent> mockedIntent = Mockito.mockConstruction(Intent.class)) {

            // APPEL DE LA METHODE PRIVÉE VIA RÉFLEXION
            Method method = MenuDeconnexionService.class.getDeclaredMethod("deconnecter", Activity.class);
            method.setAccessible(true);
            method.invoke(menuService, activity);

            // VERIFICATION 1 : Affichage du Toast
            mockedToast.verify(() -> Toast.makeText(eq(activity), anyInt(), eq(Toast.LENGTH_SHORT)));

            // VERIFICATION 2 : Nettoyage des données
            // On vérifie les appels sur l'instance mockée injectée
            verify(preferenceService).effacerIdentite();
            verify(preferenceService).effacerToken();

            // VERIFICATION 3 : Navigation
            Intent intentCree = mockedIntent.constructed().get(0);
            verify(intentCree).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            verify(activity).startActivity(intentCree);
            verify(activity).finish();
        }
    }

    private void injecterChampPrive(String nomChamp, Object valeur) throws Exception {
        Field field = MenuDeconnexionService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(menuService, valeur);
    }
}