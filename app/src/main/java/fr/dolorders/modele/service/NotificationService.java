/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * NotificationService.java
 */
package fr.dolorders.modele.service;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import fr.dolorders.R;

/**
 * Service responsable de l'affichage des retours
 * visuels à l'utilisateur via des boîtes de dialogue.
 * Ce service gère principalement la pop-up
 * de synchronisation multi-étapes (Clients + Articles)
 * et les messages d'erreur standards.
 *
 * @author Erwan Thierry
 * @author Valentin Munier-Génie
 */
public class NotificationService {

    private static final int COULEUR_SUCCES = Color.parseColor("#2E7D32");
    private static final int COULEUR_ERREUR = Color.RED;
    private static final int NOMBRE_TOTAL_TACHES = 2;
    private final Context context;
    private AlertDialog dialog;
    private ImageView iconClients;
    private TextView textClients;
    private ProgressBar progressBarClients;
    private ImageView iconArticles;
    private TextView textArticles;
    private ProgressBar progressBarArticles;
    private Button btnTerminer;
    private boolean clientsSucces = false;
    private boolean articlesSucces = false;
    private int compteurTachesTerminees = 0;
    private Runnable actionFermeture;

    /**
     * Constructeur par défaut.
     * @param context Le contexte de l'activité (nécessaire pour l'inflation des vues).
     */
    public NotificationService(Context context) {
        this.context = context;
    }

    /**
     * Initialise et affiche la fenêtre modale de synchronisation.
     * <p>
     * Cette méthode prépare l'interface pour le suivi de deux tâches parallèles.
     * La fenêtre est bloquante jusqu'à la fin des traitements.
     * </p>
     *
     * @param onFermeture Action à exécuter lorsque l'utilisateur clique sur "TERMINER".
     */
    public void demarrerMultiSynchronisation(Runnable onFermeture) {
        initialiserEtat(onFermeture);

        View vueDialogue = gonflerVue();
        lierVues(vueDialogue);
        configurerListeners();

        afficherDialogue(vueDialogue);
    }

    /**
     * Met à jour l'état visuel de la ligne "Clients".
     *
     * @param estEnSucces True si l'import a réussi, False sinon.
     * @param message Le message de résultat à afficher.
     */
    public void setClientsTermine(boolean estEnSucces, String message) {
        this.clientsSucces = estEnSucces;
        mettreAJourLigne(iconClients, textClients, progressBarClients, estEnSucces, message);
        incrementerEtVerifierFin();
    }

    /**
     * Met à jour l'état visuel de la ligne "Articles".
     *
     * @param estEnSucces True si l'import a réussi, False sinon.
     * @param message Le message de résultat à afficher.
     */
    public void setArticlesTermine(boolean estEnSucces, String message) {
        this.articlesSucces = estEnSucces;
        mettreAJourLigne(iconArticles, textArticles, progressBarArticles, estEnSucces, message);
        incrementerEtVerifierFin();
    }

    /**
     * Affiche une pop-up d'alerte simple (titre + message).
     * Ferme toute pop-up précédente si elle est ouverte.
     */
    public void afficherMessageErreur(String titre, String message) {
        fermerDialogueSiOuvert();

        new AlertDialog.Builder(context)
                .setTitle(titre)
                .setMessage(message)
                .setIcon(R.drawable.ic_attention)
                .setPositiveButton("Compris", (d, i) -> d.dismiss())
                .show();
    }

    private void initialiserEtat(Runnable onFermeture) {
        this.actionFermeture = onFermeture;
        this.compteurTachesTerminees = 0;
    }

    private View gonflerVue() {
        return LayoutInflater.from(context).inflate(R.layout.dialog_synchronisation, null);
    }

    private void lierVues(View view) {
        // Partie Clients
        iconClients = view.findViewById(R.id.img_icon_clients);
        textClients = view.findViewById(R.id.tv_status_clients);
        progressBarClients = view.findViewById(R.id.pb_clients);

        // Partie Articles
        iconArticles = view.findViewById(R.id.img_icon_articles);
        textArticles = view.findViewById(R.id.tv_status_articles);
        progressBarArticles = view.findViewById(R.id.pb_articles);

        // Bouton
        btnTerminer = view.findViewById(R.id.btn_terminer_sync);
    }

    private void configurerListeners() {
        if (btnTerminer != null) {
            btnTerminer.setOnClickListener(v -> {
                fermerDialogueSiOuvert();
                if (actionFermeture != null) {
                    actionFermeture.run();
                }
            });
        }
    }

    private void afficherDialogue(View view) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setCancelable(false);
        builder.setView(view);

        dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.drawable.dialog_holo_light_frame);
        }

        dialog.show();
    }

    private void mettreAJourLigne(ImageView icon, TextView tv, ProgressBar pb, boolean succes, String msg) {
        if (dialog == null || !dialog.isShowing()) return;

        pb.setVisibility(View.GONE);

        int couleurFinale = succes ? COULEUR_SUCCES : COULEUR_ERREUR;
        int iconeFinale = succes ? android.R.drawable.btn_star_big_on : android.R.drawable.ic_delete;

        icon.setImageResource(iconeFinale);
        icon.setColorFilter(couleurFinale);

        tv.setText(msg);
        tv.setTextColor(couleurFinale);
    }

    private void incrementerEtVerifierFin() {
        compteurTachesTerminees++;

        boolean toutesTachesFinies = compteurTachesTerminees >= NOMBRE_TOTAL_TACHES;

        if (toutesTachesFinies && btnTerminer != null) {
            btnTerminer.setVisibility(View.VISIBLE);
        }
    }

    public void fermerDialogueSiOuvert() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }

    /**
     * Affiche une pop-up générique (Succès, Info ou Erreur).
     *
     * @param titre         Le titre de la fenêtre.
     * @param message       Le corps du message.
     * @param estUneErreur  Si true, affiche une icône rouge d'alerte. Si false, une icône d'info.
     * @param actionAuClic  (Optionnel) Code à exécuter quand l'utilisateur clique sur "OK". Peut être null.
     */
    public void afficherPopUpGeneral(String titre, String message, boolean estUneErreur, Runnable actionAuClic) {
        fermerDialogueSiOuvert();

        int icone = estUneErreur ? R.drawable.ic_attention : R.drawable.ic_info;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(titre)
            .setMessage(message)
            .setIcon(icone)
            .setCancelable(true)
            .setPositiveButton("OUI", (dialogInterface, i) -> {
                dialogInterface.dismiss();
                // Exécuter l'action si elle existe
                if (actionAuClic != null) {
                    actionAuClic.run();
                }
            })
            .setNegativeButton("NON", (dialogInterface, i) -> {
                dialogInterface.dismiss();
            });

        dialog = builder.create();
        dialog.show();
    }

    /**
     * Affiche une pop-up avec deux actions personnalisables.
     */
    public void afficherPopUpDoubleAction(String titre, String message, 
                                         String texteAction1, Runnable action1,
                                         String texteAction2, Runnable action2) {
        fermerDialogueSiOuvert();

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(titre)
            .setMessage(message)
            .setIcon(R.drawable.ic_attention)
            .setCancelable(false)
            .setPositiveButton(texteAction1, (d, i) -> {
                if (action1 != null) action1.run();
            })
            .setNegativeButton(texteAction2, (d, i) -> {
                if (action2 != null) action2.run();
            });

        dialog = builder.create();
        dialog.show();
    }

    /**
     * Affiche une pop-up informative bloquante avec un seul bouton.
     */
    public void afficherPopUpInfoBloquante(String titre, String message, String texteBouton, Runnable actionAuClic) {
        fermerDialogueSiOuvert();

        new AlertDialog.Builder(context)
                .setTitle(titre)
                .setMessage(message)
                .setIcon(R.drawable.ic_attention)
                .setCancelable(false)
                .setPositiveButton(texteBouton, (d, i) -> {
                    if (actionAuClic != null) actionAuClic.run();
                })
                .show();
    }

    /**
     * Prépare une boîte de dialogue avec une ProgressBar pour le téléversement.
     * Réutilise la logique de création de dialogue de la classe.
     *
     * @param total Nombre total de clients à envoyer.
     * @return Un tableau contenant [AlertDialog, ProgressBar].
     */
    public Object[] afficherProgressTeleversement(int total) {
        // Configuration de la barre de progression
        ProgressBar progressBar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(total);
        progressBar.setPadding(60, 40, 60, 20);

        // Construction du dialogue via Builder
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Téléversement Dolibarr")
               .setMessage("Initialisation de l'envoi...")
               .setView(progressBar)
               .setCancelable(false);

        dialog = builder.create();
        dialog.show();

        // Préparation du retour propre
        Object[] composants = {dialog, progressBar};
        return composants;
    }

    /**
     * @return True si l'import des clients a réussi.
     */
    public boolean isClientsSucces() {
        return clientsSucces;
    }

    /**
     * @return True si l'import des articles a réussi.
     */
    public boolean isArticlesSucces() {
        return articlesSucces;
    }

    /**
     * Réinitialise les états de succès avant une nouvelle synchronisation.
     */
    public void resetEtatsSynchronisation() {
        this.clientsSucces = false;
        this.articlesSucces = false;
    }
}