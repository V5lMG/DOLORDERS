/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * NotificationService.java
 */
package fr.dolorders.modele.service;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import fr.dolorders.R;

/**
 * Service responsable des retours visuels globaux de l'application.
 * <p>
 * Cette classe centralise la création des boîtes de dialogue (Dialogs)
 * pour éviter la duplication de code UI dans les activités.
 * Elle gère deux types de notifications :
 * <ul>
 * <li>Le chargement bloquant (pendant les appels réseaux).</li>
 * <li>Les messages d'erreur ou d'information (pop-up standard).</li>
 * </ul>
 * </p>
 */
public class NotificationService {

    private final Context context;
    private AlertDialog dialog;
    private int compteurChargement = 0;

    /**
     * Initialise le service avec le contexte de l'activité courante.
     *
     * @param context Contexte nécessaire pour instancier les AlertDialog.
     */
    public NotificationService(Context context) {
        this.context = context;
    }

    /**
     * Affiche une modale de chargement bloquante avec une barre de progression.
     * <p>
     * Cette méthode construit programmatically (sans XML externe) une vue
     * contenant un message et un spinner infini.
     * La fenêtre est modale (non annulable par l'utilisateur) pour garantir
     * l'intégrité des traitements asynchrones (ex: Synchronisation Dolibarr).
     * </p>
     *
     * @param message Le texte explicatif affiché au dessus de la barre (ex: "Synchronisation...").
     */
    public void afficherChargement(String message) {
        compteurChargement++;

        // Évite l'empilement de plusieurs pop-ups si on appelle deux fois la méthode
        if (dialog != null && dialog.isShowing()) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setCancelable(false); // L'utilisateur ne doit pas interrompre le processus

        // Construction dynamique du Layout
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 40);
        layout.setGravity(Gravity.CENTER);

        // Configuration du message
        TextView tvMessage = new TextView(context);
        tvMessage.setText(message);
        tvMessage.setTextSize(18f);
        tvMessage.setTextColor(Color.BLACK);
        tvMessage.setGravity(Gravity.CENTER);
        layout.addView(tvMessage);

        // Configuration de la barre de progression (Style Horizontal Indéterminé)
        ProgressBar progressBar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true); // Animation continue (durée inconnue)

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = 40;
        layout.addView(progressBar, params);

        builder.setView(layout);
        dialog = builder.create();

        // Application d'un fond standard propre si disponible
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.drawable.dialog_holo_light_frame);
        }

        dialog.show();
    }

    /**
     * Affiche une pop-up d'alerte standard pour informer l'utilisateur d'un problème.
     * <p>
     * Utilise l'icône d'attention personnalisée définie dans les ressources.
     * L'exécution n'est pas bloquante, mais nécessite une action "Compris" pour fermer.
     * </p>
     *
     * @param titre   Le titre de la fenêtre (Ex: "Erreur connexion").
     * @param message Le détail du problème ou l'instruction à suivre.
     */
    public void afficherMessageErreur(String titre, String message) {
        forcerFermeture();

        new AlertDialog.Builder(context)
                .setTitle(titre)
                .setMessage(message)
                .setIcon(R.drawable.ic_attention)
                .setPositiveButton("Compris", (dialogInterface, i) -> dialogInterface.dismiss())
                .show();
    }

    /**
     * Ferme la pop-up de chargement si elle est actuellement visible.
     * <p>
     * Cette méthode doit être appelée systématiquement à la fin d'un traitement asynchrone
     * (dans le onSuccess ou le onError) pour libérer l'interface.
     * </p>
     */
    public void cacherChargement() {
        // Une tâche est finie, on décrémente
        compteurChargement--;

        // Sécurité : on empêche le compteur de passer en négatif
        if (compteurChargement < 0) {
            compteurChargement = 0;
        }

        // On ferme SEULEMENT si plus aucune tâche n'est en cours
        if (compteurChargement == 0 && dialog != null && dialog.isShowing()) {
            dialog.dismiss();
            dialog = null;
        }
    }

    /**
     * Méthode de secours pour forcer la fermeture (ex: en cas de crash critique)
     * Réinitialise le compteur à 0.
     */
    public void forcerFermeture() {
        compteurChargement = 0;
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
            dialog = null;
        }
    }
}