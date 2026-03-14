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
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Service responsable de l'affichage des retours visuels via des modales.
 * Gere la pop-up de synchro multi-etapes et les erreurs.
 *
 * @author Erwan Thierry
 * @author Valentin Munier-Génie
 */
public class NotificationService {

    /** Nombre de taches a accomplir lors de la synchronisation. */
    private static final int NOMBRE_TOTAL_TACHES = 2;

    /** Contexte de l'activite ou de l'application. */
    private final Context context;

    /** Fenetre modale actuellement affichee a l'ecran. */
    private AlertDialog dialog;

    /** Icone de statut pour le traitement des clients. */
    private ImageView iconClients;

    /** Texte indiquant l'avancement pour les clients. */
    private TextView textClients;

    /** Barre de progression pour le traitement des clients. */
    private ProgressBar progressBarClients;

    /** Icone de statut pour le traitement des articles. */
    private ImageView iconArticles;

    /** Texte indiquant l'avancement pour les articles. */
    private TextView textArticles;

    /** Barre de progression pour le traitement des articles. */
    private ProgressBar progressBarArticles;

    /** Bouton permettant de clore la fenetre a la fin. */
    private Button btnTerminer;

    /** Indicateur de reussite pour le traitement des clients. */
    private boolean clientsSucces = false;

    /** Indicateur de reussite pour le traitement des articles. */
    private boolean articlesSucces = false;

    /** Compteur du nombre de traitements termines. */
    private int compteurTachesTerminees = 0;

    /** Action specifique a lancer a la fermeture de la fenetre. */
    private Runnable actionFermeture;

    /**
     * Constructeur par defaut.
     *
     * @param context Le contexte de l'activite
     */
    public NotificationService(Context context) {
        this.context = context;
    }

    /**
     * Initialise et affiche la fenetre modale de synchronisation.
     *
     * @param onFermeture Action a executer au clic sur "TERMINER"
     */
    public void demarrerMultiSynchronisation(Runnable onFermeture) {
        initialiserEtat(onFermeture);
        View vueDialogue = gonflerVue();
        lierVues(vueDialogue);
        configurerListeners();
        afficherDialogue(vueDialogue);
    }

    /**
     * Met a jour l'etat visuel de la ligne "Clients".
     *
     * @param estEnSucces True si l'import a reussi, False sinon
     * @param message Le message de resultat a afficher
     */
    public void setClientsTermine(boolean estEnSucces, String message) {
        this.clientsSucces = estEnSucces;
        mettreAJourLigne(
                iconClients, textClients, progressBarClients,
                estEnSucces, message
        );
        incrementerEtVerifierFin();
    }

    /**
     * Met a jour l'etat visuel de la ligne "Articles".
     *
     * @param estEnSucces True si l'import a reussi, False sinon
     * @param message Le message de resultat a afficher
     */
    public void setArticlesTermine(boolean estEnSucces, String message) {
        this.articlesSucces = estEnSucces;
        mettreAJourLigne(
                iconArticles, textArticles, progressBarArticles,
                estEnSucces, message
        );
        incrementerEtVerifierFin();
    }

    /**
     * Affiche une pop-up d'alerte simple avec titre et message.
     *
     * @param titre Titre de la popup
     * @param message Contenu du message
     */
    public void afficherMessageErreur(String titre, String message) {
        fermerDialogueSiOuvert();

        new AlertDialog.Builder(context)
                .setTitle(titre)
                .setMessage(message)
                .setIcon(R.drawable.ic_attention)
                .setPositiveButton(R.string.notification_compris,
                        (d, i) -> d.dismiss())
                .show();
    }

    /**
     * Affiche une popup specifique aux erreurs de connexion internet.
     */
    public void afficherPopupErreurInternet() {
        fermerDialogueSiOuvert();

        LayoutInflater inf = LayoutInflater.from(context);
        View dView = inf.inflate(R.layout.dialog_conflit_suppression, null);

        View layoutHead = dView.findViewById(R.id.layout_header_dialog);
        layoutHead.setVisibility(View.VISIBLE);

        TextView txtTitre = dView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dView.findViewById(R.id.txt_intro_conflit);
        Button btnAnnuler = dView.findViewById(R.id.btn_annuler_conflit);
        Button btnAction = dView.findViewById(R.id.btn_supprimer_tout_conflit);

        txtTitre.setText(context.getString(
                R.string.tel_msg_erreur_internet_titre
        ));
        txtIntro.setText(context.getString(R.string.tel_msg_erreur_internet));

        dView.findViewById(R.id.txt_question_conflit).setVisibility(View.GONE);
        dView.findViewById(R.id.container_commandes).setVisibility(View.GONE);
        btnAnnuler.setVisibility(View.GONE);

        btnAction.setText(R.string.btn_commun_retour);
        btnAction.setOnClickListener(v -> dialog.dismiss());

        dialog = new AlertDialog.Builder(context)
                .setView(dView)
                .setCancelable(true)
                .create();

        dialog.show();
    }

    /**
     * Reinitialise les variables d'etat avant un nouveau traitement.
     *
     * @param onFermeture Action a executer a la fermeture
     */
    private void initialiserEtat(Runnable onFermeture) {
        this.actionFermeture = onFermeture;
        this.compteurTachesTerminees = 0;
        this.clientsSucces = false;
        this.articlesSucces = false;
    }

    /**
     * Instancie la vue de la boite de dialogue depuis le fichier XML.
     *
     * @return La vue generee
     */
    private View gonflerVue() {
        return LayoutInflater.from(context)
                .inflate(R.layout.dialog_synchronisation, null);
    }

    /**
     * Associe les elements graphiques de la vue aux attributs de la classe.
     *
     * @param view La vue contenant les elements
     */
    private void lierVues(View view) {
        iconClients = view.findViewById(R.id.img_icon_clients);
        textClients = view.findViewById(R.id.tv_status_clients);
        progressBarClients = view.findViewById(R.id.pb_clients);

        iconArticles = view.findViewById(R.id.img_icon_articles);
        textArticles = view.findViewById(R.id.tv_status_articles);
        progressBarArticles = view.findViewById(R.id.pb_articles);

        btnTerminer = view.findViewById(R.id.btn_terminer_sync);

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

        if (progressBarClients != null) {
            progressBarClients.setVisibility(View.VISIBLE);
        }
        if (progressBarArticles != null) {
            progressBarArticles.setVisibility(View.VISIBLE);
        }

        if (btnTerminer != null) {
            btnTerminer.setVisibility(View.GONE);
            btnTerminer.setText(R.string.tel_dialog_btn_terminer);
        }
    }

    /**
     * Definit les actions au clic sur les elements interactifs.
     */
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

    /**
     * Construit et affiche la boite de dialogue modale a l'ecran.
     *
     * @param view La vue a inserer dans la boite de dialogue
     */
    private void afficherDialogue(View view) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setCancelable(false);
        builder.setView(view);

        dialog = builder.create();

        if (dialog.getWindow() != null) {
            int res = android.R.drawable.dialog_holo_light_frame;
            dialog.getWindow().setBackgroundDrawableResource(res);
        }

        dialog.show();
    }

    /**
     * Actualise l'aspect visuel d'une ligne d'avancement.
     *
     * @param icon L'icone a modifier
     * @param tv Le texte a mettre a jour
     * @param pb La barre de progression a masquer
     * @param succes True si la tache est reussie, false sinon
     * @param msg Le message a afficher
     */
    private void mettreAJourLigne(
            ImageView icon, TextView tv, ProgressBar pb,
            boolean succes, String msg) {

        if (dialog != null && dialog.isShowing()) {
            if (pb != null) pb.setVisibility(View.GONE);

            int resCouleur = succes ? R.color.vert : R.color.rouge;

            // Resolution de l'ID pour obtenir la vraie couleur
            int colFinale = androidx.core.content.ContextCompat.getColor(
                    context, resCouleur
            );

            int icFinale = succes
                    ? android.R.drawable.btn_star_big_on
                    : android.R.drawable.ic_delete;

            if (icon != null) {
                icon.setImageResource(icFinale);
                icon.setColorFilter(colFinale);
                icon.setVisibility(View.VISIBLE);
            }

            if (tv != null) {
                tv.setText(msg);
                tv.setTextColor(colFinale);
            }
        }
    }

    /**
     * Compte les taches finies et affiche le bouton de fin si necessaire.
     */
    private void incrementerEtVerifierFin() {
        compteurTachesTerminees++;
        boolean toutesTachesFinies =
                compteurTachesTerminees >= NOMBRE_TOTAL_TACHES;

        if (toutesTachesFinies && btnTerminer != null) {
            btnTerminer.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Ferme la boite de dialogue courante si elle est affichee.
     */
    public void fermerDialogueSiOuvert() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }

    /**
     * Affiche une pop-up stylisee Dolibarr avec boutons Oui/Non.
     *
     * @param titre Titre de la popup
     * @param message Message a afficher
     * @param auClic Action sur le bouton de validation
     */
    public void afficherPopUpGeneral(String titre, String message, Runnable auClic) {

        String btnOui = context.getString(R.string.btn_oui);
        String btnNon = context.getString(R.string.btn_non);
        afficherPopUpStylise(titre, message, btnOui, btnNon, auClic);
    }

    /**
     * Affiche la pop-up apres creation client.
     *
     * @param titre Titre de la popup
     * @param message Message a afficher
     * @param auClic Action sur le bouton "Oui, creer"
     */
    public void afficherPopUpClientCree(
            String titre, String message, Runnable auClic) {

        String btnOui = context.getString(R.string.btn_oui_creer);
        String btnNon = context.getString(R.string.btn_non);
        afficherPopUpStylise(titre, message, btnOui, btnNon, auClic);
    }

    /**
     * Logique interne pour afficher la popup de confirmation.
     *
     * @param titre Titre
     * @param msg Message d'intro
     * @param txtOui Texte validation
     * @param txtNon Texte annulation
     * @param auClic Callback de validation
     */
    private void afficherPopUpStylise(
            String titre, String msg, String txtOui, String txtNon,
            Runnable auClic) {

        fermerDialogueSiOuvert();

        LayoutInflater inf = LayoutInflater.from(context);
        View dView = inf.inflate(R.layout.dialog_conflit_suppression, null);

        View layoutHead = dView.findViewById(R.id.layout_header_dialog);
        if (layoutHead != null) layoutHead.setVisibility(View.VISIBLE);

        assignerTextesEtBoutonsStylise(dView, titre, msg, txtOui, txtNon, auClic);

        dialog = new AlertDialog.Builder(context)
                .setView(dView)
                .setCancelable(true)
                .create();
        dialog.show();
    }

    /**
     * Assigne les textes et associe les actions aux composants de la popup.
     *
     * @param dView Vue de la boite de dialogue
     * @param titre Titre de la popup
     * @param msg Message informatif
     * @param txtOui Texte du bouton de validation
     * @param txtNon Texte du bouton d'annulation
     * @param auClic Action a executer a la validation
     */
    private void assignerTextesEtBoutonsStylise(
            View dView, String titre, String msg, String txtOui, String txtNon,
            Runnable auClic) {

        TextView txtTitre = dView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dView.findViewById(R.id.txt_intro_conflit);
        TextView txtQuestion = dView.findViewById(R.id.txt_question_conflit);
        Button btnNon = dView.findViewById(R.id.btn_annuler_conflit);
        Button btnOui = dView.findViewById(R.id.btn_supprimer_tout_conflit);

        if (txtTitre != null) txtTitre.setText(titre);
        if (txtIntro != null) txtIntro.setText(msg);

        if (txtQuestion != null) txtQuestion.setVisibility(View.GONE);
        View cont = dView.findViewById(R.id.container_commandes);
        if (cont != null) cont.setVisibility(View.GONE);

        if (btnNon != null) {
            btnNon.setText(txtNon);
            btnNon.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnOui != null) {
            btnOui.setText(txtOui);
            btnOui.setOnClickListener(v -> {
                dialog.dismiss();
                if (auClic != null) auClic.run();
            });
        }
    }

    /**
     * Affiche une popup gerant les conflits d'articles dans le panier.
     *
     * @param actionCumuler Callback pour cumuler
     * @param actionRemplacer Callback pour remplacer
     * @param actionAnnuler Callback pour annuler
     */
    public void afficherPopupFusionArticle(
            Runnable actionCumuler, Runnable actionRemplacer,
            Runnable actionAnnuler) {

        fermerDialogueSiOuvert();

        LayoutInflater inf = LayoutInflater.from(context);
        View dView = inf.inflate(R.layout.dialog_conflit_suppression, null);

        View layoutHead = dView.findViewById(R.id.layout_header_dialog);
        layoutHead.setVisibility(View.VISIBLE);

        TextView txtTitre = dView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dView.findViewById(R.id.txt_intro_conflit);
        Button btnRemplace = dView.findViewById(R.id.btn_annuler_conflit);
        Button btnCumule = dView.findViewById(R.id.btn_supprimer_tout_conflit);
        Button btnAnnul = dView.findViewById(R.id.btn_neutre_conflit);

        txtTitre.setText(R.string.notification_article_deja_present);
        txtIntro.setText(R.string.notification_article_deja_present_detail);

        dView.findViewById(R.id.txt_question_conflit).setVisibility(View.GONE);
        dView.findViewById(R.id.container_commandes).setVisibility(View.GONE);

        btnCumule.setText(R.string.notification_cumuler);
        btnCumule.setOnClickListener(v -> {
            dialog.dismiss();
            if (actionCumuler != null) actionCumuler.run();
        });

        btnRemplace.setText(R.string.notification_remplacer);
        btnRemplace.setOnClickListener(v -> {
            dialog.dismiss();
            if (actionRemplacer != null) actionRemplacer.run();
        });

        btnAnnul.setVisibility(View.VISIBLE);
        btnAnnul.setText(R.string.notification_annuler);
        btnAnnul.setOnClickListener(v -> {
            dialog.dismiss();
            if (actionAnnuler != null) actionAnnuler.run();
        });

        dialog = new AlertDialog.Builder(context)
                .setView(dView)
                .setCancelable(false)
                .create();
        dialog.show();
    }

    /**
     * Affiche une popup stylisee listant des commandes liees a un conflit.
     *
     * @param titre Titre
     * @param msgIntro Texte d'introduction
     * @param msgQuestion Question finale
     * @param txtBtnOui Libelle du bouton de validation
     * @param commandes Liste des commandes
     * @param codeErr Code technique optionnel
     * @param auClic Action au clic sur Oui
     */
    public void afficherPopUpListeCommandes(
            String titre, String msgIntro, String msgQuestion,
            String txtBtnOui, List<Commande> commandes,
            String codeErr, Runnable auClic) {

        fermerDialogueSiOuvert();

        LayoutInflater inf = LayoutInflater.from(context);
        View dView = inf.inflate(R.layout.dialog_conflit_suppression, null);

        assignerTextesListeCommandes(
                dView, titre, msgIntro, msgQuestion, txtBtnOui, codeErr, auClic
        );
        remplirListeCommandesConflit(dView, inf, commandes);

        dialog = new AlertDialog.Builder(context)
                .setView(dView)
                .setCancelable(false)
                .create();
        dialog.show();
    }

    /**
     * Assigne les textes et les boutons specifiques au dialogue des conflits.
     *
     * @param dView La vue courante
     * @param titre Le titre de l'alerte
     * @param msgIntro Le paragraphe introductif
     * @param msgQuestion La question de fin de boite de dialogue
     * @param txtBtnOui Le texte pour l'action positive
     * @param codeErr Un eventuel code d'erreur a cacher ou afficher
     * @param auClic Action sur le bouton positif
     */
    private void assignerTextesListeCommandes(
            View dView, String titre, String msgIntro, String msgQuestion,
            String txtBtnOui, String codeErr, Runnable auClic) {

        TextView txtTitre = dView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dView.findViewById(R.id.txt_intro_conflit);
        TextView txtQst = dView.findViewById(R.id.txt_question_conflit);
        TextView txtErr = dView.findViewById(R.id.txt_code_erreur_cache);
        Button btnAnnuler = dView.findViewById(R.id.btn_annuler_conflit);
        Button btnOui = dView.findViewById(R.id.btn_supprimer_tout_conflit);

        if (txtTitre != null) txtTitre.setText(titre);
        if (txtIntro != null) txtIntro.setText(msgIntro);

        if (txtQst != null) {
            if (msgQuestion != null) {
                txtQst.setText(msgQuestion);
                txtQst.setVisibility(View.VISIBLE);
            } else {
                txtQst.setVisibility(View.GONE);
            }
        }

        if (txtErr != null) {
            if (codeErr != null && !codeErr.isEmpty()) {
                txtErr.setText(codeErr);
                txtErr.setVisibility(View.VISIBLE);
            } else {
                txtErr.setVisibility(View.GONE);
            }
        }

        if (btnAnnuler != null) {
            if (msgQuestion == null) {
                btnAnnuler.setVisibility(View.GONE);
            } else {
                btnAnnuler.setVisibility(View.VISIBLE);
                btnAnnuler.setText(R.string.btn_annuler);
                btnAnnuler.setOnClickListener(v -> dialog.dismiss());
            }
        }

        if (btnOui != null) {
            btnOui.setText(txtBtnOui);
            btnOui.setOnClickListener(v -> {
                dialog.dismiss();
                if (auClic != null) auClic.run();
            });
        }
    }

    /**
     * Ajoute les elements visuels pour chaque commande concernee.
     *
     * @param dView La vue parente
     * @param inf L'instanciateur de vue
     * @param commandes La liste des commandes en conflit
     */
    private void remplirListeCommandesConflit(
            View dView, LayoutInflater inf, List<Commande> commandes) {

        LinearLayout cont = dView.findViewById(R.id.container_commandes);

        if (cont != null && commandes != null) {
            for (Commande c : commandes) {
                View item = inf.inflate(
                        R.layout.item_commande_conflit, cont, false
                );

                TextView txtDate = item.findViewById(R.id.txt_date_conflit);
                TextView txtTotal = item.findViewById(R.id.txt_total_conflit);
                TextView txtArts = item.findViewById(R.id.txt_articles_conflit);

                String dateCmd = DateUtilitaire.formaterDatePourAffichage(
                        c.getDateCommande()
                );
                String strDate = context.getString(
                        R.string.dialog_conflit_commande_date, dateCmd
                );
                txtDate.setText(strDate);

                txtTotal.setText(String.format(
                        Locale.FRANCE, "%.2f €", c.getTotalTTC()
                ));

                StringBuilder sb = new StringBuilder();
                if (c.getLignes() != null) {
                    for (int i = 0; i < c.getLignes().size(); i++) {
                        LigneCommande lc = c.getLignes().get(i);
                        if (lc != null && lc.getArticle() != null) {
                            sb.append("• ").append(lc.getArticle().getLabel())
                                    .append(" — ×<b>")
                                    .append(lc.getQuantite()).append("</b>");
                            if (i < c.getLignes().size() - 1) {
                                sb.append("<br/>");
                            }
                        }
                    }
                }

                txtArts.setText(Html.fromHtml(
                        sb.toString(), Html.FROM_HTML_MODE_LEGACY
                ));

                cont.addView(item);
            }
        }
    }

    /**
     * Affiche une popup de chargement global.
     *
     * @param onFermeture Callback a la fermeture
     */
    public void afficherPopUpChargement(Runnable onFermeture) {
        demarrerMultiSynchronisation(onFermeture);
    }

    /**
     * Prepare une boite de dialogue avec une ProgressBar pour le televersement.
     *
     * @param total Nombre total d'elements
     * @return Tableau [AlertDialog, ProgressBar]
     */
    public Object[] afficherProgressTeleversement(int total) {
        int style = android.R.attr.progressBarStyleHorizontal;
        ProgressBar pb = new ProgressBar(context, null, style);
        pb.setMax(total);
        pb.setPadding(60, 40, 60, 20);

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(R.string.notification_televersement_dolibarr)
                .setMessage(R.string.notification_televersement_initialisation)
                .setView(pb)
                .setCancelable(false);

        dialog = builder.create();
        dialog.show();

        return new Object[]{dialog, pb};
    }

    /**
     * Verifie si la synchronisation des clients est un succes.
     *
     * @return True si ok
     */
    public boolean isClientsSucces() {
        return clientsSucces;
    }

    /**
     * Verifie si la synchronisation des articles est un succes.
     *
     * @return True si ok
     */
    public boolean isArticlesSucces() {
        return articlesSucces;
    }

    /**
     * Reinitialise les etats de succes avant une nouvelle synchronisation.
     */
    public void resetEtatsSynchronisation() {
        this.clientsSucces = false;
        this.articlesSucces = false;
        this.compteurTachesTerminees = 0;
    }

    /**
     * Affiche un message via Toast a partir d'une ressource string.
     *
     * @param messageRes Identifiant de la chaine de caracteres
     */
    public void afficherToast(int messageRes) {
        if (context != null && messageRes != 0) {
            Toast.makeText(
                    context,
                    context.getString(messageRes),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}