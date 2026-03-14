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
 * Activité finale du processus de création d'une commande.
 * Affiche le récapitulatif du client et des articles, permet de modifier les lignes,
 * et de sauvegarder la commande localement.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ResumeCommandeActivite extends BaseActivite {

    /** Clé pour l'article ajouté dans l'Intent */
    public static final String EXTRA_ARTICLE_AJOUTE = "article_ajoute";

    /** Clé pour la quantité ajoutée dans l'Intent */
    public static final String EXTRA_QUANTITE_AJOUTEE = "quantite_ajoutee";

    /** Clé pour la remise ajoutée dans l'Intent */
    public static final String EXTRA_REMISE_AJOUTEE = "remise_ajoutee";

    /** Clé pour le timestamp de saisie dans l'Intent */
    public static final String EXTRA_TMS_SAISIE = "tms_saisie";

    /** Clé pour la commande existante (mode visualisation/modification) */
    public static final String EXTRA_COMMANDE_EXISTANTE = "commande_existante";

    /** Clé pour le flag du mode visualisation */
    public static final String EXTRA_MODE_VISUALISATION = "mode_visualisation";

    /** Service gérant les données temporaires de la commande en cours */
    private ResumeCommandeService resumeService;

    /** Service gérant la persistance et les calculs des commandes */
    private CommandeService commandeService;

    /** Service pour l'affichage des popups et notifications */
    private NotificationService notificationService;

    /** Indicateur si l'activité est en mode lecture seule */
    private boolean isModeVisualisation = false;

    /** Indicateur si l'activité permet la modification d'une commande stockée */
    private boolean isModeModification = false;

    /** Objet de la commande chargée depuis le stockage local */
    private Commande commandeExistante = null;

    /** Adaptateur pour lier les lignes de commande à la liste */
    private ArrayAdapter<LigneCommande> adapter;

    /** Widget texte affichant le nom du client */
    private TextView lblNomClient;

    /** Widget texte affichant l'adresse du client */
    private TextView lblAdresseClient;

    /** Widget texte affichant le téléphone du client */
    private TextView lblTelClient;

    /** Widget texte affichant le mail du client */
    private TextView lblMailClient;

    /** Widget texte affiché si aucun article n'est présent */
    private TextView aucunArticle;

    /** Widget liste affichant le détail des articles */
    private ListView listView;

    /** Widget texte affichant le nombre total d'articles */
    private TextView lblTotalArticles;

    /** Widget texte affichant le prix total TTC */
    private TextView lblTotalPrix;

    /** Bouton d'action à gauche (Retour ou Annuler) */
    private MaterialButton btnGauche;

    /** Bouton d'action à droite (Modifier ou Sauvegarder) */
    private MaterialButton btnDroite;

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_resume;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_resume_titre, R.drawable.ic_caddie, true);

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
     * Analyse l'Intent pour charger soit une nouvelle commande, soit une existante.
     * @param intent Intent reçu.
     */
    private void traiterIntentEntrant(Intent intent) {
        if (intent.hasExtra(EXTRA_COMMANDE_EXISTANTE)) {
            chargerCommandeExistante(intent);
        } else if (intent.hasExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE)) {
            resumeService.setClient((Client) intent.getSerializableExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE));
        }
    }

    /**
     * Charge les données d'une commande déjà enregistrée pour visualisation ou modification.
     * @param intent Intent contenant l'objet Commande.
     */
    private void chargerCommandeExistante(Intent intent) {
        commandeExistante = (Commande) intent.getSerializableExtra(EXTRA_COMMANDE_EXISTANTE);
        isModeVisualisation = intent.getBooleanExtra(EXTRA_MODE_VISUALISATION, false);

        if (commandeExistante != null) {
            resumeService.getLignesCommande().clear();
            ClientService clientService = new ClientService(this);
            Client client = clientService.recupererClientParId(commandeExistante.getIdClient());
            if (client == null) {
                client = new Client();
                client.setId(commandeExistante.getIdClient());
                client.setNom(commandeExistante.getNomClient());
            }
            resumeService.setClient(client);
            if (commandeExistante.getLignes() != null) {
                resumeService.getLignesCommande().addAll(commandeExistante.getLignes());
            }
        }
    }

    /**
     * Configure l'adaptateur pour la liste des articles de la commande.
     */
    private void configurerAdapter() {
        adapter = new ArrayAdapter<LigneCommande>(this, R.layout.item_ligne_commande, resumeService.getLignesCommande()) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View vue = convertView != null ? convertView : getLayoutInflater().inflate(R.layout.item_ligne_commande, parent, false);
                mettreAJourLigneVue(vue, getItem(position), position);
                return vue;
            }
        };
        listView.setAdapter(adapter);
    }

    /**
     * Met à jour les libellés et les boutons d'action d'une ligne d'article.
     * @param vue Vue de la ligne.
     * @param ligne Objet ligne de commande.
     * @param position Index de la ligne dans la liste.
     */
    private void mettreAJourLigneVue(View vue, LigneCommande ligne, int position) {
        if (ligne != null) {
            Article art = ligne.getArticle();
            TextView txtTitre = vue.findViewById(R.id.txt_titre_ligne);
            TextView txtSousTitre = vue.findViewById(R.id.txt_sous_titre_ligne);
            ImageView btnEdit = vue.findViewById(R.id.btn_modifier_ligne);
            ImageView btnDelete = vue.findViewById(R.id.btn_supprimer_ligne);

            txtTitre.setText(String.format(Locale.FRANCE, getString(R.string.resume_commande_ligne_titre), ligne.getQuantite(), art.getLabel()));
            txtSousTitre.setText(formaterDetailsPrix(ligne));

            int visibiliteBoutons = (isModeVisualisation && !isModeModification) ? View.GONE : View.VISIBLE;
            btnEdit.setVisibility(visibiliteBoutons);
            btnDelete.setVisibility(visibiliteBoutons);

            btnDelete.setOnClickListener(v -> confirmerSuppressionLigne(position, art));
            btnEdit.setOnClickListener(v -> lancerModificationLigne(ligne, art));
        }
    }

    /**
     * Génère le texte de détail du prix (PU, Remise, Total) pour une ligne.
     * @param ligne Ligne de commande.
     * @return Chaîne formatée.
     */
    private String formaterDetailsPrix(LigneCommande ligne) {
        String details;
        if (ligne.getPourcentageRemise() > 0) {
            details = String.format(Locale.FRANCE, getString(R.string.resume_commande_details_prix_remise),
                    ligne.getPrixUnitaire(), ligne.getPourcentageRemise(), ligne.getPrixTotalLigne());
        } else {
            details = String.format(Locale.FRANCE, getString(R.string.resume_commande_details_prix),
                    ligne.getPrixUnitaire(), ligne.getPrixTotalLigne());
        }
        return details;
    }

    /**
     * Redirige vers l'activité de choix d'article pour modifier une ligne existante.
     * @param ligne Ligne à modifier.
     * @param art Article de la ligne.
     */
    private void lancerModificationLigne(LigneCommande ligne, Article art) {
        Intent intentEdit = new Intent(this, ChoixArticleActivite.class);
        intentEdit.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, resumeService.getClient());
        intentEdit.putExtra(getString(R.string.choix_article_extra_article_modifier), art);
        intentEdit.putExtra(getString(R.string.choix_article_extra_qte_initiale), ligne.getQuantite());
        intentEdit.putExtra(getString(R.string.choix_article_extra_remise_initiale), ligne.getPourcentageRemise());
        intentEdit.putExtra(getString(R.string.choix_article_extra_est_modification), true);
        if (isModeModification && commandeExistante != null) {
            intentEdit.putExtra(getString(R.string.resume_commande_extra_edition_commande_existante), true);
            intentEdit.putExtra(getString(R.string.resume_commande_extra_commande_source), commandeExistante);
        }
        startActivity(intentEdit);
    }

    /**
     * Gère le retour de l'activité de choix d'article après un ajout ou une modif.
     * @param intent Intent de retour.
     */
    private void gererRetourAjoutArticle(Intent intent) {
        if (intent.hasExtra(EXTRA_ARTICLE_AJOUTE)) {
            traiterAjoutArticle(intent);
        }
    }

    /**
     * Extrait les données de l'article ajouté et applique la logique d'insertion.
     * @param intent Intent contenant les données.
     */
    private void traiterAjoutArticle(Intent intent) {
        if (intent.hasExtra(getString(R.string.resume_commande_extra_commande_source))) {
            commandeExistante = (Commande) intent.getSerializableExtra(getString(R.string.resume_commande_extra_commande_source));
            isModeModification = true;
        }

        Article article = (Article) intent.getSerializableExtra(EXTRA_ARTICLE_AJOUTE);
        int qte = intent.getIntExtra(EXTRA_QUANTITE_AJOUTEE, 1);
        int remise = intent.getIntExtra(EXTRA_REMISE_AJOUTEE, 0);
        String tms = intent.getStringExtra(EXTRA_TMS_SAISIE);
        if (tms == null) tms = DateUtilitaire.getMaintenantDate();

        appliquerLogiqueAjout(article, qte, remise, tms, intent.getBooleanExtra(getString(R.string.resume_commande_extra_retour_modification), false));

        if (intent.getBooleanExtra(getString(R.string.resume_commande_extra_edition_commande_existante), false)) {
            activerModeModification();
        }
    }

    /**
     * Ajoute, remplace ou propose le cumul pour un article dans la commande.
     * @param article L'article.
     * @param qte Sa quantité.
     * @param remise Sa remise.
     * @param tms Timestamp de saisie.
     * @param estRetourModif True si on vient d'une modification explicite.
     */
    private void appliquerLogiqueAjout(Article article, int qte, int remise, String tms, boolean estRetourModif) {
        if (estRetourModif) {
            resumeService.ajouterOuRemplacerLigne(article, qte, remise, tms);
            notifierModification(getString(R.string.resume_commande_toast_article_mis_a_jour));
        } else if (resumeService.estArticleDejaPresent(article)) {
            afficherBoiteDialogueCumul(article, qte, remise, tms);
        } else {
            resumeService.ajouterOuRemplacerLigne(article, qte, remise, tms);
            notifierModification(getString(R.string.resume_commande_toast_article_ajoute));
        }
    }

    /**
     * Met à jour l'interface et informe l'utilisateur du résultat de l'action.
     * @param message Message à afficher dans le Toast.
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
     * Définit le texte et les actions des boutons en fonction du mode (Visu/Modif/Création).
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
        btnGauche.setText(getString(R.string.resume_commande_btn_retour_commandes));
        btnGauche.setBackgroundColor(getResources().getColor(R.color.gris_diviseur));
        btnGauche.setTextColor(getResources().getColor(R.color.noir));
        btnGauche.setOnClickListener(v -> finish());

        btnDroite.setVisibility(View.VISIBLE);
        btnDroite.setText(getString(R.string.resume_commande_btn_modifier_commande));
        btnDroite.setOnClickListener(v -> activerModeModification());
    }

    /**
     * Configure les boutons pour le mode modification d'une commande existante.
     */
    private void configurerBoutonsModeModification() {
        btnGauche.setVisibility(View.VISIBLE);
        btnGauche.setText(getString(R.string.resume_commande_btn_retour_commandes));
        btnGauche.setBackgroundColor(getResources().getColor(R.color.gris_texte));
        btnGauche.setOnClickListener(v -> finish());

        btnDroite.setVisibility(View.VISIBLE);
        btnDroite.setText(getString(R.string.commande_resume_btn_ajouter_autre_article));
        btnDroite.setOnClickListener(this::ajouterAutreArticle);
    }

    /**
     * Configure les boutons pour le processus de création initiale.
     */
    private void configurerBoutonsModeCreation() {
        btnGauche.setVisibility(View.VISIBLE);
        btnGauche.setText(getString(R.string.commande_resume_btn_ajouter_autre_article));
        btnGauche.setOnClickListener(this::ajouterAutreArticle);

        btnDroite.setVisibility(View.VISIBLE);
        btnDroite.setText(getString(R.string.commande_resume_btn_sauvegarder));
        btnDroite.setOnClickListener(this::sauvegarderCommande);
    }

    /**
     * Active l'état de modification et rafraîchit l'interface pour afficher les options.
     */
    private void activerModeModification() {
        isModeModification = true;
        mettreAJourBoutonsAction();
        adapter.notifyDataSetChanged();
    }

    /**
     * Enregistre immédiatement l'état actuel de la commande modifiée dans le stockage local.
     */
    private void sauvegarderModificationsImmediates() {
        if (commandeExistante != null) {
            commandeExistante.setLignes(resumeService.getLignesCommande());
            commandeExistante.setTotalTTC(resumeService.getPrixTotalCommande());
            if (!commandeService.modifierCommandeLocal(commandeExistante)) {
                Toast.makeText(this, getString(R.string.resume_commande_toast_sauvegarde_auto_echec), Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * Affiche une alerte pour confirmer la suppression d'une ligne d'article.
     * @param position Index de la ligne.
     * @param article L'article pour affichage dans le message.
     */
    private void confirmerSuppressionLigne(int position, Article article) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.resume_commande_dialog_supprimer_article_titre))
                .setMessage(getString(R.string.resume_commande_dialog_supprimer_article_message, article.getLabel()))
                .setPositiveButton(getString(R.string.btn_supprimer), (dialog, which) -> {
                    resumeService.supprimerLigne(position);
                    traiterSuppressionLigne();
                })
                .setNegativeButton(getString(R.string.btn_annuler), null)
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
        Toast.makeText(this, getString(R.string.resume_commande_toast_ligne_suppr), Toast.LENGTH_SHORT).show();
    }

    /**
     * Affiche une boîte de dialogue demandant à l'utilisateur s'il veut cumuler ou remplacer
     * un article déjà présent dans le panier.
     * @param article L'article en doublon.
     * @param qte Nouvelle quantité.
     * @param remise Nouvelle remise.
     * @param tms Timestamp.
     */
    private void afficherBoiteDialogueCumul(Article article, int qte, int remise, String tms) {
        notificationService.afficherPopupFusionArticle(
                () -> { // Action Cumuler
                    resumeService.cumulerQuantite(article, qte, remise, tms);
                    finaliserActionDialogue(getString(R.string.resume_commande_toast_quantites_mises_a_jour));
                },
                () -> { // Action Remplacer
                    resumeService.ajouterOuRemplacerLigne(article, qte, remise, tms);
                    finaliserActionDialogue(getString(R.string.resume_commande_toast_article_mis_a_jour));
                },
                null // Action Annuler
        );
    }

    /**
     * Met à jour l'interface après une action utilisateur dans un dialogue.
     * @param message Message informatif.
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
     * Remplit les champs d'information du client avec les données du service.
     */
    private void afficherInfosClient() {
        Client client = resumeService.getClient();
        if (client != null) {
            lblNomClient.setText(getString(R.string.commande_resume_partie_details_client_nom, client.getNom()));
            lblAdresseClient.setText(getString(R.string.commande_resume_partie_details_client_adresse, client.getAdresse(), client.getVille()));
            lblTelClient.setText(getString(R.string.commande_resume_partie_details_client_tel, client.getTelephone()));
            lblMailClient.setText(getString(R.string.commande_resume_partie_details_client_mail, client.getMail()));
        }
    }

    /**
     * Met à jour les widgets affichant le nombre d'articles et le prix total de la commande.
     */
    private void mettreAJourTotaux() {
        lblTotalArticles.setText(getString(R.string.commande_resume_nb_articles, resumeService.getNombreArticlesTotal()));
        String prixFormate = String.format(Locale.FRANCE, getString(R.string.generique_devise_euro), resumeService.getPrixTotalCommande());
        lblTotalPrix.setText(getString(R.string.commande_resume_total_commande, prixFormate));
    }

    /**
     * Redirige l'utilisateur vers la page de choix d'article pour en ajouter un nouveau.
     * @param v Vue cliquée.
     */
    public void ajouterAutreArticle(View v) {
        Intent intent = new Intent(this, ChoixArticleActivite.class);
        intent.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, resumeService.getClient());
        if (isModeModification && commandeExistante != null) {
            intent.putExtra(getString(R.string.resume_commande_extra_edition_commande_existante), true);
            intent.putExtra(getString(R.string.resume_commande_extra_commande_source), commandeExistante);
        }
        startActivity(intent);
    }

    /**
     * Valide l'état de la commande et lance la procédure de sauvegarde définitive.
     * @param v Vue cliquée.
     */
    public void sauvegarderCommande(View v) {
        boolean valide = true;
        if (resumeService.getLignesCommande().isEmpty()) {
            Toast.makeText(this, R.string.commande_resume_aucun_article_ajoute, Toast.LENGTH_LONG).show();
            valide = false;
        } else if (resumeService.getClient() == null) {
            Toast.makeText(this, getString(R.string.resume_commande_erreur_aucun_client), Toast.LENGTH_LONG).show();
            valide = false;
        }

        if (valide) {
            traiterSauvegarde();
        }
    }

    /**
     * Appelle le service pour enregistrer la commande en local et redirige vers l'accueil.
     */
    private void traiterSauvegarde() {
        boolean succes = commandeService.sauvegarderNouvelleCommande(
                resumeService.getClient(),
                resumeService.getLignesCommande(),
                resumeService.getPrixTotalCommande()
        );

        if (succes) {
            Toast.makeText(this, getString(R.string.resume_commande_toast_cree), Toast.LENGTH_LONG).show();
            ResumeCommandeService.reinitialiserCommande();
            Intent intent = new Intent(this, AccueilActivite.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, getString(R.string.resume_commande_erreur_sauvegarde), Toast.LENGTH_LONG).show();
        }
    }
}
