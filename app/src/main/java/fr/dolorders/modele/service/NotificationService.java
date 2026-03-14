/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * NotificationService.java
 */
package fr.dolorders.modele.service;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.utilitaire.DateUtilitaire;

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
                .setPositiveButton(R.string.notification_compris, (d, i) -> d.dismiss())
                .show();
    }

    public void afficherPopupErreurInternet() {
        fermerDialogueSiOuvert();

        LayoutInflater inflater = LayoutInflater.from(context);
        View dialogView = inflater.inflate(R.layout.dialog_conflit_suppression, null);

        View layoutHeader = dialogView.findViewById(R.id.layout_header_dialog);
        layoutHeader.setVisibility(View.VISIBLE);

        TextView txtTitre = dialogView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dialogView.findViewById(R.id.txt_intro_conflit);
        Button btnAnnuler = dialogView.findViewById(R.id.btn_annuler_conflit);
        Button btnAction = dialogView.findViewById(R.id.btn_supprimer_tout_conflit);

        txtTitre.setText(context.getString(R.string.tel_msg_erreur_internet_titre));
        txtIntro.setText(context.getString(R.string.tel_msg_erreur_internet));

        // Cacher les éléments inutiles
        dialogView.findViewById(R.id.txt_question_conflit).setVisibility(View.GONE);
        dialogView.findViewById(R.id.container_commandes).setVisibility(View.GONE);
        btnAnnuler.setVisibility(View.GONE);

        btnAction.setText(R.string.btn_commun_retour);
        btnAction.setOnClickListener(v -> dialog.dismiss());


        dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        dialog.show();
    }

    private void initialiserEtat(Runnable onFermeture) {
        this.actionFermeture = onFermeture;
        this.compteurTachesTerminees = 0;
        this.clientsSucces = false;
        this.articlesSucces = false;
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

        // Initialisation visuelle : On cache les icônes au départ
        if (iconClients != null) {
            iconClients.setVisibility(View.VISIBLE);
            iconClients.setImageResource(android.R.drawable.stat_sys_download);
            iconClients.setColorFilter(Color.GRAY);
        }
        if (iconArticles != null) {
            iconArticles.setVisibility(View.VISIBLE);
            iconArticles.setImageResource(android.R.drawable.stat_sys_download);
            iconArticles.setColorFilter(Color.GRAY);
        }
        
        if (progressBarClients != null) progressBarClients.setVisibility(View.VISIBLE);
        if (progressBarArticles != null) progressBarArticles.setVisibility(View.VISIBLE);

        if (btnTerminer != null) {
            btnTerminer.setVisibility(View.GONE);
            btnTerminer.setText(R.string.tel_dialog_btn_terminer);
        }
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

        if (pb != null) pb.setVisibility(View.GONE);

        int couleurFinale = succes ? COULEUR_SUCCES : COULEUR_ERREUR;
        int iconeFinale = succes ? android.R.drawable.btn_star_big_on : android.R.drawable.ic_delete;

        if (icon != null) {
            icon.setImageResource(iconeFinale);
            icon.setColorFilter(couleurFinale);
            icon.setVisibility(View.VISIBLE);
        }

        if (tv != null) {
            tv.setText(msg);
            tv.setTextColor(couleurFinale);
        }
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
     * Affiche une pop-up générique stylisée Dolibarr avec boutons Oui/Non standards.
     */
    public void afficherPopUpGeneral(String titre, String message, boolean estUneErreur, Runnable actionAuClic) {
        afficherPopUpStylise(titre, message, context.getString(R.string.btn_oui), context.getString(R.string.btn_non), actionAuClic);
    }

    /**
     * Affiche la pop-up spécifique après création client avec "Oui, créer" et "Non".
     */
    public void afficherPopUpClientCree(String titre, String message, Runnable actionAuClic) {
        afficherPopUpStylise(titre, message, context.getString(R.string.btn_oui_creer), context.getString(R.string.btn_non), actionAuClic);
    }

    /**
     * Logique interne pour afficher une popup avec le layout dolibarr et des textes de boutons variables.
     */
    private void afficherPopUpStylise(String titre, String message, String texteOui, String texteNon, Runnable actionAuClic) {
        fermerDialogueSiOuvert();

        LayoutInflater inflater = LayoutInflater.from(context);
        View dialogView = inflater.inflate(R.layout.dialog_conflit_suppression, null);

        // Récupération du header pour s'assurer qu'il est visible
        View layoutHeader = dialogView.findViewById(R.id.layout_header_dialog);
        if (layoutHeader != null) {
            layoutHeader.setVisibility(View.VISIBLE);
        }

        TextView txtTitre = dialogView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dialogView.findViewById(R.id.txt_intro_conflit);
        TextView txtQuestion = dialogView.findViewById(R.id.txt_question_conflit);
        Button btnNon = dialogView.findViewById(R.id.btn_annuler_conflit);
        Button btnOui = dialogView.findViewById(R.id.btn_supprimer_tout_conflit);

        if (txtTitre != null) txtTitre.setText(titre);
        if (txtIntro != null) txtIntro.setText(message);
        
        // On cache les éléments spécifiques à la suppression de commande
        if (txtQuestion != null) txtQuestion.setVisibility(View.GONE);
        View container = dialogView.findViewById(R.id.container_commandes);
        if (container != null) container.setVisibility(View.GONE);

        if (btnNon != null) {
            btnNon.setText(texteNon);
            btnNon.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnOui != null) {
            btnOui.setText(texteOui);
            btnOui.setOnClickListener(v -> {
                dialog.dismiss();
                if (actionAuClic != null) actionAuClic.run();
            });
        }

        dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        dialog.show();
    }

    public void afficherPopupFusionArticle(Runnable actionCumuler, Runnable actionRemplacer, Runnable actionAnnuler) {
        fermerDialogueSiOuvert();

        LayoutInflater inflater = LayoutInflater.from(context);
        View dialogView = inflater.inflate(R.layout.dialog_conflit_suppression, null);

        View layoutHeader = dialogView.findViewById(R.id.layout_header_dialog);
        layoutHeader.setVisibility(View.VISIBLE);

        TextView txtTitre = dialogView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dialogView.findViewById(R.id.txt_intro_conflit);
        Button btnRemplacer = dialogView.findViewById(R.id.btn_annuler_conflit);
        Button btnCumuler = dialogView.findViewById(R.id.btn_supprimer_tout_conflit);
        Button btnAnnuler = dialogView.findViewById(R.id.btn_neutre_conflit);

        txtTitre.setText(R.string.notification_article_deja_present);
        txtIntro.setText(R.string.notification_article_deja_present_detail);

        // Cacher les éléments inutiles
        dialogView.findViewById(R.id.txt_question_conflit).setVisibility(View.GONE);
        dialogView.findViewById(R.id.container_commandes).setVisibility(View.GONE);

        // Configurer les boutons
        btnCumuler.setText(R.string.notification_cumuler);
        btnCumuler.setOnClickListener(v -> {
            dialog.dismiss();
            if (actionCumuler != null) actionCumuler.run();
        });

        btnRemplacer.setText(R.string.notification_remplacer);
        btnRemplacer.setOnClickListener(v -> {
            dialog.dismiss();
            if (actionRemplacer != null) actionRemplacer.run();
        });

        btnAnnuler.setVisibility(View.VISIBLE);
        btnAnnuler.setText(R.string.notification_annuler);
        btnAnnuler.setOnClickListener(v -> {
            dialog.dismiss();
            if (actionAnnuler != null) actionAnnuler.run();
        });


        dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        dialog.show();
    }

    /**
     * Affiche une popup stylisée listant des commandes liées à un conflit ou une erreur.
     * Mutualise la logique entre AccueilActivite (erreur ERP) et ClientActivite (suppression client).
     *
     * @param titre          Titre de la popup.
     * @param messageIntro   Texte d'introduction.
     * @param messageQuestion Question finale (peut être null).
     * @param texteBoutonOui Libellé du bouton d'action.
     * @param commandes      Liste des commandes à afficher.
     * @param codeErreurBrut Code technique optionnel à afficher discrètement.
     * @param actionAuClic   Action à exécuter au clic sur le bouton Oui.
     */
    public void afficherPopUpListeCommandes(String titre, String messageIntro, String messageQuestion,
                                            String texteBoutonOui, List<Commande> commandes,
                                            String codeErreurBrut, Runnable actionAuClic) {
        fermerDialogueSiOuvert();

        LayoutInflater inflater = LayoutInflater.from(context);
        View dialogView = inflater.inflate(R.layout.dialog_conflit_suppression, null);

        TextView txtTitre = dialogView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dialogView.findViewById(R.id.txt_intro_conflit);
        TextView txtQuestion = dialogView.findViewById(R.id.txt_question_conflit);
        TextView txtErreurCache = dialogView.findViewById(R.id.txt_code_erreur_cache);
        LinearLayout container = dialogView.findViewById(R.id.container_commandes);
        Button btnAnnuler = dialogView.findViewById(R.id.btn_annuler_conflit);
        Button btnOui = dialogView.findViewById(R.id.btn_supprimer_tout_conflit);

        if (txtTitre != null) txtTitre.setText(titre);
        if (txtIntro != null) txtIntro.setText(messageIntro);

        if (txtQuestion != null) {
            if (messageQuestion != null) {
                txtQuestion.setText(messageQuestion);
                txtQuestion.setVisibility(View.VISIBLE);
            } else {
                txtQuestion.setVisibility(View.GONE);
            }
        }

        if (txtErreurCache != null) {
            if (codeErreurBrut != null && !codeErreurBrut.isEmpty()) {
                txtErreurCache.setText(codeErreurBrut);
                txtErreurCache.setVisibility(View.VISIBLE);
            } else {
                txtErreurCache.setVisibility(View.GONE);
            }
        }

        if (btnAnnuler != null) {
            if (messageQuestion == null) {
                btnAnnuler.setVisibility(View.GONE);
            } else {
                btnAnnuler.setVisibility(View.VISIBLE);
                btnAnnuler.setText(R.string.btn_annuler);
                btnAnnuler.setOnClickListener(v -> dialog.dismiss());
            }
        }

        if (btnOui != null) {
            btnOui.setText(texteBoutonOui);
            btnOui.setOnClickListener(v -> {
                dialog.dismiss();
                if (actionAuClic != null) actionAuClic.run();
            });
        }

        // Remplissage de la liste des commandes
        if (container != null && commandes != null) {
            for (Commande c : commandes) {
                View itemView = inflater.inflate(R.layout.item_commande_conflit, container, false);

                TextView txtDate = itemView.findViewById(R.id.txt_date_conflit);
                TextView txtTotal = itemView.findViewById(R.id.txt_total_conflit);
                TextView txtArticles = itemView.findViewById(R.id.txt_articles_conflit);

                txtDate.setText(context.getString(R.string.dialog_conflit_commande_date,
                        DateUtilitaire.formaterDatePourAffichage(c.getDateCommande())));
                txtTotal.setText(String.format(Locale.FRANCE, "%.2f €", c.getTotalTTC()));

                StringBuilder summaryBuilder = new StringBuilder();
                if (c.getLignes() != null) {
                    for (int i = 0; i < c.getLignes().size(); i++) {
                        LigneCommande lc = c.getLignes().get(i);
                        if (lc != null && lc.getArticle() != null) {
                            summaryBuilder.append("• ").append(lc.getArticle().getLabel())
                                    .append(" — ×<b>").append(lc.getQuantite()).append("</b>");
                            if (i < c.getLignes().size() - 1) summaryBuilder.append("<br/>");
                        }
                    }
                }
                txtArticles.setText(Html.fromHtml(summaryBuilder.toString(), Html.FROM_HTML_MODE_LEGACY));

                container.addView(itemView);
            }
        }

        dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        dialog.show();
    }

    /**
     * Affiche un message d'avertissement stylisé si le client possède des commandes locales.
     * Utilise un layout personnalisé pour un rendu professionnel style Dolibarr.
     */
    public void afficherPopupConflitCommande(Client client, List<Commande> commandes, Runnable actionSuppression) {
        String titre = context.getString(R.string.dialog_conflit_titre);
        String intro = context.getString(R.string.dialog_conflit_intro, client.getNom(), commandes.size());
        String question = context.getString(R.string.dialog_conflit_question);
        String boutonOui = context.getString(R.string.btn_tout_supprimer);

        afficherPopUpListeCommandes(titre, intro, question, boutonOui, commandes, null, actionSuppression);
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
     * Affiche une popup de chargement.
     */
    public void afficherPopUpChargement(String titre, String message, Runnable onFermeture) {
        demarrerMultiSynchronisation(onFermeture);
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
        builder.setTitle(R.string.notification_televersement_dolibarr)
               .setMessage(R.string.notification_televersement_initialisation)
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
        this.compteurTachesTerminees = 0;
    }
}
