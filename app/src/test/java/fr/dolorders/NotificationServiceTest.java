/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * NotificationServiceTest.java
 */
package fr.dolorders;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import fr.dolorders.R;
import fr.dolorders.modele.service.NotificationService;

/**
 * Classe de tests unitaires pour NotificationService.
 * <p>
 * Utilise Robolectric pour simuler l'environnement graphique Android.
 * Permet de vérifier que les Dialogs sont bien créés avec les bons textes
 * sans avoir besoin d'un émulateur physique.
 * </p>
 */
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE) // Évite de chercher le manifest Android réel
public class NotificationServiceTest {

    private NotificationService notificationService;
    private Context context;

    @Before
    public void setUp() {
        // Pour afficher des Dialogs, il faut un contexte d'Activité.
        // Robolectric nous permet d'en créer une "fausse" très rapidement.
        Activity activity = Robolectric.buildActivity(Activity.class).create().get();
        context = activity;
        notificationService = new NotificationService(context);
    }

    /**
     * Teste l'affichage de la modale de chargement.
     * Vérifie :
     * 1. Que la fenêtre s'ouvre.
     * 2. Qu'elle n'est pas annulable (setCancelable(false)).
     * 3. Que le texte affiché correspond au paramètre.
     */
    @Test
    public void afficherChargement_OuvertureCorrecte() {
        String messageAttendu = "Chargement en cours...";
        notificationService.afficherChargement(messageAttendu);

        // On demande à Robolectric de récupérer la dernière Dialog affichée
        AlertDialog dialog = (AlertDialog) ShadowAlertDialog.getLatestDialog();

        assertNotNull("Une dialog devrait être affichée", dialog);
        assertTrue("La dialog doit être visible", dialog.isShowing());
        assertFalse("Le chargement ne doit pas être annulable par l'utilisateur", isCancelable(dialog));

        // Inspection de la vue interne pour trouver le TextView créé dynamiquement
        // Le layout créé dans le service est un LinearLayout contenant un TextView en premier enfant (ou parmi les enfants)
        TextView textVus = findTextViewInDialog(dialog, messageAttendu);
        assertNotNull("Le message doit être présent dans la vue", textVus);
        assertEquals(messageAttendu, textVus.getText().toString());
    }

    /**
     * Vérifie que si on appelle deux fois afficherChargement,
     * une seule fenêtre reste gérée (pas de superposition).
     */
    @Test
    public void afficherChargement_EmpecheDoublons() {
        notificationService.afficherChargement("Premier");
        AlertDialog dialog1 = (AlertDialog) ShadowAlertDialog.getLatestDialog();

        notificationService.afficherChargement("Deuxieme");

        // Comme le service fait "if (dialog != null && dialog.isShowing()) return;",
        // la deuxième demande est ignorée. Le message affiché doit rester "Premier".
        TextView textVus = findTextViewInDialog(dialog1, "Premier");
        assertNotNull("Le premier message doit toujours être là", textVus);
        assertEquals("Premier", textVus.getText().toString());
    }

    /**
     * Teste la fermeture de la modale de chargement.
     */
    @Test
    public void cacherChargement_FermeLaFenetre() {
        notificationService.afficherChargement("Test");
        AlertDialog dialog = (AlertDialog) ShadowAlertDialog.getLatestDialog();

        assertTrue(dialog.isShowing());

        notificationService.cacherChargement();

        assertFalse("La dialog devrait être fermée (dismiss)", dialog.isShowing());
    }

    /**
     * Vérifie que cacherChargement ne plante pas si aucune fenêtre n'est ouverte.
     */
    @Test
    public void cacherChargement_SansFenetreOuverte_NePlantePas() {
        // Aucun appel préalable à afficherChargement
        try {
            notificationService.cacherChargement();
        } catch (Exception e) {
            throw new AssertionError("La méthode ne devrait pas lever d'exception si dialog est null", e);
        }
    }

    /**
     * Teste l'affichage d'un message d'erreur standard.
     * Vérifie le titre, le message et la présence du bouton positif.
     */
    @Test
    public void afficherMessageErreur_AfficheContenuCorrect() {
        String titre = "Erreur Critique";
        String message = "Impossible de joindre le serveur.";

        notificationService.afficherMessageErreur(titre, message);

        AlertDialog dialog = (AlertDialog) ShadowAlertDialog.getLatestDialog();
        ShadowAlertDialog shadowDialog = shadowOf(dialog);

        assertNotNull(dialog);
        assertEquals(titre, shadowDialog.getTitle());
        assertEquals(message, shadowDialog.getMessage());

        // Vérifie que l'icône est bien définie (on compare la ressource ID)
        assertEquals(R.drawable.ic_attention, shadowDialog.getIconId());

        // Vérifie qu'il y a un bouton "Compris" (Positive Button)
        assertNotNull("Le bouton positif doit exister", dialog.getButton(AlertDialog.BUTTON_POSITIVE));
        assertEquals("Compris", dialog.getButton(AlertDialog.BUTTON_POSITIVE).getText());
    }

    // --- Méthodes utilitaires pour inspecter les vues ---

    /**
     * Helper pour vérifier si une dialog est annulable via Robolectric.
     * (La méthode isCancelable() n'est pas toujours exposée directement sur l'objet Dialog).
     */
    private boolean isCancelable(AlertDialog dialog) {
        return shadowOf(dialog).isCancelable();
    }

    /**
     * Parcourt l'arborescence de la Dialog pour trouver un TextView contenant le texte cherché.
     * Nécessaire car la vue est construite programmatically (new LinearLayout...).
     */
    private TextView findTextViewInDialog(AlertDialog dialog, String expectedText) {
        // On récupère la vue racine personnalisée injectée par builder.setView()
        View view = shadowOf(dialog).getView();
        if (view == null) return null;

        // Recherche naïve dans les enfants directs (suffisant vu le code du Service)
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof TextView) {
                    TextView tv = (TextView) child;
                    if (tv.getText().toString().equals(expectedText)) {
                        return tv;
                    }
                }
            }
        }
        return null;
    }
}