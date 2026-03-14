/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ResumeCommandeActivite.java
 */
package fr.dolorders.controleur;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.service.CommandeService;
import fr.dolorders.modele.service.NotificationService;
import fr.dolorders.modele.service.ResumeCommandeService;
import fr.dolorders.modele.service.ClientService;
import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Activite finale du processus de creation d'une commande.
 * Affiche le recapitulatif et permet la sauvegarde locale.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ResumeCommandeActivite extends BaseActivite {

    /** Cle pour l'article ajoute dans l'Intent. */
    public static final String EXTRA_ARTICLE_AJOUTE = "article_ajoute";

    /** Cle pour la quantite ajoutee dans l'Intent. */
    public static final String EXTRA_QUANTITE_AJOUTEE = "quantite_ajoutee";

    /** Cle pour la remise ajoutee dans l'Intent. */
    public static final String EXTRA_REMISE_AJOUTEE = "remise_ajoutee";

    /** Cle pour le timestamp de saisie dans l'Intent. */
    public static final String EXTRA_TMS_SAISIE = "tms_saisie";

    /** Cle pour la commande existante (mode visualisation/modification). */
    public static final String EXTRA_COMMANDE_EXISTANTE = "commande_existante";

    /** Cle pour le flag du mode visualisation. */
    public static final String EXTRA_MODE_VISUALISATION = "mode_visualisation";

    /** Service gerant les donnees temporaires de la commande en cours. */
    private ResumeCommandeService resumeService;

    /** Service gerant la persistance et les calculs des commandes. */
    private CommandeService commandeService;

    /** Service pour l'affichage des popups et notifications. */
    private NotificationService notificationService;

    /** Indicateur si l'activite est en mode lecture seule. */
    private boolean isModeVisualisation = false;

    /** Indicateur si l'activite permet la modification d'une commande. */
    private boolean isModeModification = false;

    /** Objet de la commande chargee depuis le stockage local. */
    private Commande commandeExistante = null;

    /** Adaptateur pour lier les lignes de commande a la liste. */
    private ArrayAdapter<LigneCommande> adapter;

    /** Widget texte affichant le nom du client. */
    private TextView lblNomClient;

    /** Widget texte affichant l'adresse du client. */
    private TextView lblAdresseClient;

    /** Widget texte affichant le telephone du client. */
    private TextView lblTelClient;

    /** Widget texte affichant le mail du client. */
    private TextView lblMailClient;

    /** Widget texte affiche si aucun article n'est present. */
    private TextView aucunArticle;

    /** Widget liste affichant le detail des articles. */
    private ListView listView;

    /** Widget texte affichant le nombre total d'articles. */
    private TextView lblTotalArticles;

    /** Widget texte affichant le prix total TTC. */
    private TextView lblTotalPrix;

    /** Bouton d'action a gauche (Retour ou Annuler). */
    private MaterialButton btnGauche;

    /** Bouton d'action a droite (Modifier ou Sauvegarder). */
    private MaterialButton btnDroite;

    /**
     * Fournit l'identifiant du layout de l'ecran courant.
     *
     * @return L'identifiant de la ressource layout
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_resume;
    }

    /**
     * Initialise l'activite et prepare les services.
     *
     * @param savedInstanceState Etat sauvegarde de l'instance
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(
                R.string.commande_resume_titre,
                R.drawable.ic_caddie,
                true
        );

        resumeService = new ResumeCommandeService();
        commandeService = new CommandeService(this);
        notificationService = new NotificationService(this);

        initialiserVues();
        traiterIntentEntrant(getIntent());
        configurerAdapter();
        gererRetourAjoutArticle(getIntent());

        afficherInfosClient();
        mettreAJourTotaux();
        mettreAJourBoutonsAction();
    }

    /**
     * Relie les attributs aux widgets graphiques du layout.
     */
    private void initialiserVues() {
        lblNomClient = findViewById(R.id.lbl_client_nom);
        lblAdresseClient = findViewById(R.id.lbl_client_adresse);
        lblTelClient = findViewById(R.id.lbl_client_tel);
        lblMailClient = findViewById(R.id.lbl_client_mail);
        aucunArticle = findViewById(R.id.aucun_article);
        listView = findViewById(R.id.listview_resume_commande);
        lblTotalArticles = findViewById(R.id.lbl_total_articles);
        lblTotalPrix = findViewById(R.id.lbl_total_prix);
        btnGauche = findViewById(R.id.btn_ajouter_autre_article);
        btnDroite = findViewById(R.id.btn_sauvegarder_commande);
        listView.setEmptyView(aucunArticle);
    }

    /**
     * Analyse l'Intent pour charger une commande nouvelle ou existante.
     *
     * @param intent Intent recu
     */
    private void traiterIntentEntrant(Intent intent) {
        if (intent.hasExtra(EXTRA_COMMANDE_EXISTANTE)) {
            chargerCommandeExistante(intent);
        } else {
            String extraCli = ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE;
            if (intent.hasExtra(extraCli)) {
                Client client = (Client) intent.getSerializableExtra(extraCli);
                resumeService.setClient(client);
            }
        }
    }

    /**
     * Charge les donnees d'une commande deja enregistree.
     *
     * @param intent Intent contenant l'objet Commande
     */
    private void chargerCommandeExistante(Intent intent) {
        commandeExistante = (Commande) intent
                .getSerializableExtra(EXTRA_COMMANDE_EXISTANTE);
        isModeVisualisation = intent
                .getBooleanExtra(EXTRA_MODE_VISUALISATION, false);

        if (commandeExistante != null) {
            resumeService.getLignesCommande().clear();
            ClientService clientSrv = new ClientService(this);
            Client client = clientSrv.recupererClientParId(
                    commandeExistante.getIdClient()
            );

            if (client == null) {
                client = new Client();
                client.setId(commandeExistante.getIdClient());
                client.setNom(commandeExistante.getNomClient());
            }

            resumeService.setClient(client);

            if (commandeExistante.getLignes() != null) {
                resumeService.getLignesCommande()
                        .addAll(commandeExistante.getLignes());
            }
        }
    }

    /**
     * Configure l'adaptateur pour la liste des articles de la commande.
     */
    private void configurerAdapter() {
        adapter = new ArrayAdapter<>(
                this,
                R.layout.item_ligne_commande,
                resumeService.getLignesCommande()
        ) {
            @NonNull
            @Override
            public View getView(
                    int pos,
                    @Nullable View vueRecyclee,
                    @NonNull ViewGroup parent) {

                View vue = vueRecyclee;
                if (vue == null) {
                    vue = getLayoutInflater().inflate(
                            R.layout.item_ligne_commande,
                            parent,
                            false
                    );
                }
                mettreAJourLigneVue(vue, getItem(pos), pos);
                return vue;
            }
        };
        listView.setAdapter(adapter);
    }

    /**
     * Met a jour les libelles et les boutons d'action d'une ligne d'article.
     *
     * @param vue Vue de la ligne
     * @param ligne Objet ligne de commande
     * @param position Index de la ligne dans la liste
     */
    private void mettreAJourLigneVue(
            View vue,
            LigneCommande ligne,
            int position) {

        if (ligne != null) {
            Article art = ligne.getArticle();
            TextView txtTitre = vue.findViewById(R.id.txt_titre_ligne);
            TextView txtSousTitre = vue.findViewById(R.id.txt_sous_titre_ligne);
            ImageView btnEdit = vue.findViewById(R.id.btn_modifier_ligne);
            ImageView btnDelete = vue.findViewById(R.id.btn_supprimer_ligne);

            String format = getString(R.string.resume_commande_ligne_titre);
            txtTitre.setText(String.format(
                    Locale.FRANCE, format, ligne.getQuantite(), art.getLabel()
            ));
            txtSousTitre.setText(formaterDetailsPrix(ligne));

            boolean modeVisuSeul = isModeVisualisation && !isModeModification;
            int visibiliteBoutons = modeVisuSeul ? View.GONE : View.VISIBLE;

            btnEdit.setVisibility(visibiliteBoutons);
            btnDelete.setVisibility(visibiliteBoutons);

            btnDelete.setOnClickListener(v ->
                    confirmerSuppressionLigne(position, art)
            );
            btnEdit.setOnClickListener(v ->
                    lancerModificationLigne(ligne, art)
            );
        }
    }

    /**
     * Genere le texte de detail du prix pour une ligne.
     *
     * @param ligne Ligne de commande
     * @return Chaine formatee
     */
    private String formaterDetailsPrix(LigneCommande ligne) {
        String details;
        if (ligne.getPourcentageRemise() > 0) {
            String formatRemise = getString(
                    R.string.resume_commande_details_prix_remise
            );
            details = String.format(
                    Locale.FRANCE,
                    formatRemise,
                    ligne.getPrixUnitaire(),
                    ligne.getPourcentageRemise(),
                    ligne.getPrixTotalLigne()
            );
        } else {
            String formatPrix = getString(R.string.resume_commande_details_prix);
            details = String.format(
                    Locale.FRANCE,
                    formatPrix,
                    ligne.getPrixUnitaire(),
                    ligne.getPrixTotalLigne()
            );
        }
        return details;
    }

    /**
     * Redirige vers le choix d'article pour modifier une ligne existante.
     *
     * @param ligne Ligne a modifier
     * @param art Article de la ligne
     */
    private void lancerModificationLigne(LigneCommande ligne, Article art) {
        Intent intentEdit = new Intent(this, ChoixArticleActivite.class);
        String exClient = ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE;
        intentEdit.putExtra(exClient, resumeService.getClient());

        String exModif = getString(R.string.choix_article_extra_article_modifier);
        intentEdit.putExtra(exModif, art);

        String exQte = getString(R.string.choix_article_extra_qte_initiale);
        intentEdit.putExtra(exQte, ligne.getQuantite());

        String exRem = getString(R.string.choix_article_extra_remise_initiale);
        intentEdit.putExtra(exRem, ligne.getPourcentageRemise());

        String exEstMod = getString(
                R.string.choix_article_extra_est_modification
        );
        intentEdit.putExtra(exEstMod, true);

        if (isModeModification && commandeExistante != null) {
            String exEdCmd = getString(
                    R.string.resume_commande_extra_edition_commande_existante
            );
            intentEdit.putExtra(exEdCmd, true);

            String exSrc = getString(
                    R.string.resume_commande_extra_commande_source
            );
            intentEdit.putExtra(exSrc, commandeExistante);
        }
        startActivity(intentEdit);
    }

    /**
     * Gere le retour apres un ajout ou une modification.
     *
     * @param intent Intent de retour
     */
    private void gererRetourAjoutArticle(Intent intent) {
        if (intent.hasExtra(EXTRA_ARTICLE_AJOUTE)) {
            traiterAjoutArticle(intent);
        }
    }

    /**
     * Extrait les donnees de l'article ajoute et applique la logique.
     *
     * @param intent Intent contenant les donnees
     */
    private void traiterAjoutArticle(Intent intent) {
        String exSrc = getString(
                R.string.resume_commande_extra_commande_source
        );
        if (intent.hasExtra(exSrc)) {
            commandeExistante = (Commande) intent.getSerializableExtra(exSrc);
            isModeModification = true;
        }

        Article article = (Article) intent
                .getSerializableExtra(EXTRA_ARTICLE_AJOUTE);
        int qte = intent.getIntExtra(EXTRA_QUANTITE_AJOUTEE, 1);
        int remise = intent.getIntExtra(EXTRA_REMISE_AJOUTEE, 0);
        String tms = intent.getStringExtra(EXTRA_TMS_SAISIE);
        if (tms == null) {
            tms = DateUtilitaire.getMaintenantDate();
        }

        String exRetMod = getString(
                R.string.resume_commande_extra_retour_modification
        );
        boolean estRetMod = intent.getBooleanExtra(exRetMod, false);

        appliquerLogiqueAjout(article, qte, remise, tms, estRetMod);

        String exEdCmd = getString(
                R.string.resume_commande_extra_edition_commande_existante
        );
        if (intent.getBooleanExtra(exEdCmd, false)) {
            activerModeModification();
        }
    }

    /**
     * Ajoute, remplace ou propose le cumul pour un article.
     *
     * @param article L'article concerne
     * @param qte Sa quantite
     * @param remise Sa remise
     * @param tms Timestamp de saisie
     * @param isRetMod True si on vient d'une modification explicite
     */
    private void appliquerLogiqueAjout(
            Article article,
            int qte,
            int remise,
            String tms,
            boolean isRetMod) {

        if (isRetMod) {
            resumeService.ajouterOuRemplacerLigne(article, qte, remise, tms);
            String msg = getString(
                    R.string.resume_commande_toast_article_mis_a_jour
            );
            notifierModification(msg);
        } else if (resumeService.estArticleDejaPresent(article)) {
            afficherBoiteDialogueCumul(article, qte, remise, tms);
        } else {
            resumeService.ajouterOuRemplacerLigne(article, qte, remise, tms);
            String msg = getString(R.string.resume_commande_toast_article_ajoute);
            notifierModification(msg);
        }
    }

    /**
     * Met a jour l'interface et informe du resultat de l'action.
     *
     * @param message Message a afficher
     */
    private void notifierModification(String message) {
        rafraichirInterface();
        if (isModeModification) {
            sauvegarderModificationsImmediates();
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Definit le texte et les actions des boutons en fonction du mode.
     */
    private void mettreAJourBoutonsAction() {
        btnGauche.setOnClickListener(null);
        btnDroite.setOnClickListener(null);

        if (isModeVisualisation && !isModeModification) {
            configurerBoutonsModeVisualisation();
        } else if (isModeModification) {
            configurerBoutonsModeModification();
        } else {
            configurerBoutonsModeCreation();
        }
    }

    /**
     * Configure les boutons pour le mode consultation simple.
     */
    private void configurerBoutonsModeVisualisation() {
        btnGauche.setVisibility(View.VISIBLE);
        String lblGauche = getString(
                R.string.resume_commande_btn_retour_commandes
        );
        btnGauche.setText(lblGauche);

        int coulGrisDiv = ContextCompat.getColor(this, R.color.gris_diviseur);
        btnGauche.setBackgroundColor(coulGrisDiv);

        int coulNoir = ContextCompat.getColor(this, R.color.noir);
        btnGauche.setTextColor(coulNoir);
        btnGauche.setOnClickListener(v -> finish());

        btnDroite.setVisibility(View.VISIBLE);
        String lblDroite = getString(
                R.string.resume_commande_btn_modifier_commande
        );
        btnDroite.setText(lblDroite);
        btnDroite.setOnClickListener(v -> activerModeModification());
    }

    /**
     * Configure les boutons pour le mode modification.
     */
    private void configurerBoutonsModeModification() {
        btnGauche.setVisibility(View.VISIBLE);
        String lblGauche = getString(
                R.string.resume_commande_btn_retour_commandes
        );
        btnGauche.setText(lblGauche);

        int coulGrisTexte = ContextCompat.getColor(this, R.color.gris_texte);
        btnGauche.setBackgroundColor(coulGrisTexte);
        btnGauche.setOnClickListener(v -> finish());

        btnDroite.setVisibility(View.VISIBLE);
        String lblDroite = getString(
                R.string.commande_resume_btn_ajouter_autre_article
        );
        btnDroite.setText(lblDroite);
        btnDroite.setOnClickListener(this::ajouterAutreArticle);
    }

    /**
     * Configure les boutons pour le processus de creation initiale.
     */
    private void configurerBoutonsModeCreation() {
        btnGauche.setVisibility(View.VISIBLE);
        String lblGauche = getString(
                R.string.commande_resume_btn_ajouter_autre_article
        );
        btnGauche.setText(lblGauche);
        btnGauche.setOnClickListener(this::ajouterAutreArticle);

        btnDroite.setVisibility(View.VISIBLE);
        String lblDroite = getString(R.string.commande_resume_btn_sauvegarder);
        btnDroite.setText(lblDroite);
        btnDroite.setOnClickListener(this::sauvegarderCommande);
    }

    /**
     * Active l'etat de modification et rafraichit l'interface.
     */
    private void activerModeModification() {
        isModeModification = true;
        mettreAJourBoutonsAction();
        adapter.notifyDataSetChanged();
    }

    /**
     * Enregistre l'etat actuel de la commande modifiee.
     */
    private void sauvegarderModificationsImmediates() {
        if (commandeExistante != null) {
            commandeExistante.setLignes(resumeService.getLignesCommande());
            commandeExistante.setTotalTTC(resumeService.getPrixTotalCommande());

            if (!commandeService.modifierCommandeLocal(commandeExistante)) {
                String msg = getString(
                        R.string.resume_commande_toast_sauvegarde_auto_echec
                );
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * Affiche une alerte pour confirmer la suppression d'une ligne.
     *
     * @param position Index de la ligne
     * @param article L'article concerne
     */
    private void confirmerSuppressionLigne(int position, Article article) {
        String titre = getString(
                R.string.resume_commande_dialog_supprimer_article_titre
        );
        String msg = getString(
                R.string.resume_commande_dialog_supprimer_article_message,
                article.getLabel()
        );
        String btnSuppr = getString(R.string.btn_supprimer);
        String btnAnnul = getString(R.string.btn_annuler);

        new AlertDialog.Builder(this)
                .setTitle(titre)
                .setMessage(msg)
                .setPositiveButton(btnSuppr, (dialog, which) -> {
                    resumeService.supprimerLigne(position);
                    traiterSuppressionLigne();
                })
                .setNegativeButton(btnAnnul, null)
                .show();
    }

    /**
     * Finalise la suppression d'une ligne (MAJ UI et stockage).
     */
    private void traiterSuppressionLigne() {
        rafraichirInterface();
        if (isModeModification) {
            sauvegarderModificationsImmediates();
        }
        String msg = getString(R.string.resume_commande_toast_ligne_suppr);
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    /**
     * Demande a l'utilisateur s'il veut cumuler ou remplacer un doublon.
     *
     * @param article L'article en doublon
     * @param qte Nouvelle quantite
     * @param remise Nouvelle remise
     * @param tms Timestamp
     */
    private void afficherBoiteDialogueCumul(
            Article article,
            int qte,
            int remise,
            String tms) {

        notificationService.afficherPopupFusionArticle(
                () -> {
                    resumeService.cumulerQuantite(article, qte, remise, tms);
                    String msg = getString(
                            R.string.resume_commande_toast_quantites_mises_a_jour
                    );
                    finaliserActionDialogue(msg);
                },
                () -> {
                    resumeService.ajouterOuRemplacerLigne(
                            article, qte, remise, tms
                    );
                    String msg = getString(
                            R.string.resume_commande_toast_article_mis_a_jour
                    );
                    finaliserActionDialogue(msg);
                },
                null
        );
    }

    /**
     * Met a jour l'interface apres une action dans un dialogue.
     *
     * @param message Message informatif
     */
    private void finaliserActionDialogue(String message) {
        rafraichirInterface();
        if (isModeModification) {
            sauvegarderModificationsImmediates();
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    /**
     * Notifie l'adaptateur et recalcule les totaux globaux.
     */
    private void rafraichirInterface() {
        adapter.notifyDataSetChanged();
        mettreAJourTotaux();
    }

    /**
     * Remplit les champs d'information avec les donnees du client.
     */
    private void afficherInfosClient() {
        Client client = resumeService.getClient();
        if (client != null) {
            String formatNom = getString(
                    R.string.commande_resume_partie_details_client_nom
            );
            lblNomClient.setText(String.format(formatNom, client.getNom()));

            String formatAdr = getString(
                    R.string.commande_resume_partie_details_client_adresse
            );
            String adrComplet = String.format(
                    formatAdr, client.getAdresse(), client.getVille()
            );
            lblAdresseClient.setText(adrComplet);

            String formatTel = getString(
                    R.string.commande_resume_partie_details_client_tel
            );
            lblTelClient.setText(String.format(
                    formatTel, client.getTelephone()
            ));

            String formatMail = getString(
                    R.string.commande_resume_partie_details_client_mail
            );
            lblMailClient.setText(String.format(formatMail, client.getMail()));
        }
    }

    /**
     * Met a jour le nombre d'articles et le prix total de la commande.
     */
    private void mettreAJourTotaux() {
        String formatNb = getString(R.string.commande_resume_nb_articles);
        String lblNb = String.format(
                formatNb, resumeService.getNombreArticlesTotal()
        );
        lblTotalArticles.setText(lblNb);

        String devise = getString(R.string.generique_devise_euro);
        String prixFormat = String.format(
                Locale.FRANCE, devise, resumeService.getPrixTotalCommande()
        );

        String formatTot = getString(R.string.commande_resume_total_commande);
        lblTotalPrix.setText(String.format(formatTot, prixFormat));
    }

    /**
     * Redirige l'utilisateur pour ajouter un nouvel article.
     *
     * @param v Vue cliquee
     */
    public void ajouterAutreArticle(View v) {
        Intent intent = new Intent(this, ChoixArticleActivite.class);
        String exClient = ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE;
        intent.putExtra(exClient, resumeService.getClient());

        if (isModeModification && commandeExistante != null) {
            String exEdCmd = getString(
                    R.string.resume_commande_extra_edition_commande_existante
            );
            intent.putExtra(exEdCmd, true);

            String exSrc = getString(
                    R.string.resume_commande_extra_commande_source
            );
            intent.putExtra(exSrc, commandeExistante);
        }
        startActivity(intent);
    }

    /**
     * Valide l'etat de la commande et lance la sauvegarde.
     *
     * @param v Vue cliquee
     */
    public void sauvegarderCommande(View v) {
        boolean valide = true;
        if (resumeService.getLignesCommande().isEmpty()) {
            String msg = getString(R.string.commande_resume_aucun_article_ajoute);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            valide = false;
        } else if (resumeService.getClient() == null) {
            String msg = getString(R.string.resume_commande_erreur_aucun_client);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            valide = false;
        }

        if (valide) {
            traiterSauvegarde();
        }
    }

    /**
     * Enregistre la commande en local et redirige vers l'accueil.
     */
    private void traiterSauvegarde() {
        boolean succes = commandeService.sauvegarderNouvelleCommande(
                resumeService.getClient(),
                resumeService.getLignesCommande(),
                resumeService.getPrixTotalCommande()
        );

        if (succes) {
            String msg = getString(R.string.resume_commande_toast_cree);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            ResumeCommandeService.reinitialiserCommande();

            Intent intent = new Intent(this, AccueilActivite.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        } else {
            String msg = getString(R.string.resume_commande_erreur_sauvegarde);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        }
    }
}