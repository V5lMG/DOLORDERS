/*
 * NotificationServiceTest.java
 * Refactored for Clean Code compliance
 */
package fr.dolorders;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.concurrent.atomic.AtomicBoolean;

import fr.dolorders.R;
import fr.dolorders.modele.service.NotificationService;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class NotificationServiceTest {

    // Constantes pour éviter les "Magic Values"
    private static final int COULEUR_SUCCES = Color.parseColor("#2E7D32");
    private static final int COULEUR_ERREUR = Color.RED;
    private static final String MSG_OK = "OK";
    private static final String MSG_ERREUR_RESEAU = "Erreur réseau";
    private static final String MSG_CLIENTS_IMPORTES = "Clients importés";

    private NotificationService notificationService;
    private Context context;

    static {
        AppCompatDelegate.setCompatVectorFromResourcesEnabled(true);
    }

    @Before
    public void setUp() {
        Context app = ApplicationProvider.getApplicationContext();
        // Utilisation du thème NoActionBar pour garantir la compatibilité des Dialogs
        this.context = new ContextThemeWrapper(app, androidx.appcompat.R.style.Theme_AppCompat_Light_NoActionBar);
        this.notificationService = new NotificationService(context);
    }

    @Test
    public void demarrerSync_DoitOuvrirDialogueNonAnnulable() {
        demarrerSynchronisationStandard();

        AlertDialog dialog = recupererDialogActuel();

        assertNotNull("La pop-up doit être créée", dialog);
        assertTrue("La pop-up doit être visible", dialog.isShowing());
        assertFalse("L'utilisateur ne doit pas pouvoir annuler la pop-up", shadowOf(dialog).isCancelable());
    }

    @Test
    public void demarrerSync_DoitInitialiserBoutonInvisible() {
        demarrerSynchronisationStandard();

        Button btnTerminer = recupererVue(R.id.btn_terminer_sync);

        assertEquals(View.INVISIBLE, btnTerminer.getVisibility());
    }

    @Test
    public void setClientsTermine_Succes_AfficheTexteVert() {
        demarrerSynchronisationStandard();

        notificationService.setClientsTermine(true, MSG_CLIENTS_IMPORTES);

        TextView tvStatus = recupererVue(R.id.tv_status_clients);
        assertEquals(MSG_CLIENTS_IMPORTES, tvStatus.getText().toString());
        assertEquals(COULEUR_SUCCES, tvStatus.getCurrentTextColor());
    }

    @Test
    public void setClientsTermine_Echec_AfficheTexteRouge() {
        demarrerSynchronisationStandard();

        notificationService.setClientsTermine(false, MSG_ERREUR_RESEAU);

        TextView tvStatus = recupererVue(R.id.tv_status_clients);
        assertEquals(MSG_ERREUR_RESEAU, tvStatus.getText().toString());
        assertEquals(COULEUR_ERREUR, tvStatus.getCurrentTextColor());
    }

    @Test
    public void progression_BoutonResteInvisible_SiIncomplet() {
        demarrerSynchronisationStandard();

        notificationService.setClientsTermine(true, MSG_OK);

        Button btnTerminer = recupererVue(R.id.btn_terminer_sync);
        assertEquals("Le bouton ne doit pas apparaître si une seule tâche est finie",
                View.INVISIBLE, btnTerminer.getVisibility());
    }

    @Test
    public void progression_BoutonDevientVisible_SiComplet() {
        demarrerSynchronisationStandard();

        validerToutesLesTaches();

        Button btnTerminer = recupererVue(R.id.btn_terminer_sync);
        assertEquals("Le bouton doit apparaître quand tout est fini",
                View.VISIBLE, btnTerminer.getVisibility());
    }

    @Test
    public void clicBoutonTerminer_DoitExecuterCallback() {
        AtomicBoolean callbackAppele = new AtomicBoolean(false);
        // On utilise ici la méthode explicite car on a besoin d'un callback spécifique
        notificationService.demarrerMultiSynchronisation(() -> callbackAppele.set(true));

        validerToutesLesTaches();

        Button btnTerminer = recupererVue(R.id.btn_terminer_sync);
        btnTerminer.performClick();

        assertTrue("Le callback de fin doit être appelé au clic", callbackAppele.get());
    }

    // -------------------------------------------------------------------------
    // HELPERS (Méthodes utilitaires pour alléger les tests)
    // -------------------------------------------------------------------------

    /**
     * Démarre la synchro avec un callback vide (cas le plus fréquent).
     */
    private void demarrerSynchronisationStandard() {
        notificationService.demarrerMultiSynchronisation(() -> {});
    }

    /**
     * Simule la fin de toutes les tâches requises pour afficher le bouton.
     */
    private void validerToutesLesTaches() {
        notificationService.setClientsTermine(true, MSG_OK);
        notificationService.setArticlesTermine(true, MSG_OK);
    }

    private AlertDialog recupererDialogActuel() {
        return (AlertDialog) ShadowAlertDialog.getLatestDialog();
    }

    private <T extends View> T recupererVue(int viewId) {
        AlertDialog dialog = recupererDialogActuel();
        assertNotNull("Aucune boîte de dialogue n'est active", dialog);

        T vue = dialog.findViewById(viewId);
        assertNotNull("Vue introuvable ID: " + viewId, vue);
        return vue;
    }
}