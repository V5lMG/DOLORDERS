/*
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
import fr.dolorders.modele.service.ResumeCommandeService;
import fr.dolorders.modele.service.ClientService;
import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Activité finale du processus de création d'une commande :
 * <ul>
 * <li>Visualiser le récapitulatif (Client, Articles, Totaux).</li>
 * <li>Modifier une ligne (quantité) ou la supprimer.</li>
 * <li>Ajouter d'autres articles (retour à la sélection).</li>
 * <li>Valider et sauvegarder définitivement la commande.</li>
 * </ul>
 *
 * @author Xavier Taborda Rodrigo
 */
public class ResumeCommandeActivite extends BaseActivite {

    // Clés pour récupérer les données de l'activité précédente
    public static final String EXTRA_ARTICLE_AJOUTE = "article_ajoute";
    public static final String EXTRA_QUANTITE_AJOUTEE = "quantite_ajoutee";
    public static final String EXTRA_REMISE_AJOUTEE = "remise_ajoutee";
    public static final String EXTRA_TMS_SAISIE = "tms_saisie";

    // Clés pour le mode Visualisation/Modification de la page des commandes non synchro
    public static final String EXTRA_COMMANDE_EXISTANTE = "commande_existante";
    public static final String EXTRA_MODE_VISUALISATION = "mode_visualisation";

    // Modèles
    private ResumeCommandeService resumeService;
    private CommandeService commandeService;

    private boolean isModeVisualisation = false;
    private boolean isModeModification = false;
    private Commande commandeExistante = null;

    private ArrayAdapter<LigneCommande> adapter;

    private TextView lblNomClient,
            lblAdresseClient,
            lblTelClient,
            lblMailClient,
            aucunArticle;



    private ListView listView;
    private TextView lblTotalArticles,
            lblTotalPrix;

    private MaterialButton btnGauche,
                           btnDroite;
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

        Intent intent = getIntent();

        // On vient de la liste des commandes non synchro (Visualisation)
        if (intent.hasExtra(EXTRA_COMMANDE_EXISTANTE)) {
            commandeExistante = (Commande) intent.getSerializableExtra(EXTRA_COMMANDE_EXISTANTE);
            isModeVisualisation = intent.getBooleanExtra(EXTRA_MODE_VISUALISATION, false);

            // On initialise le service avec les données existantes
            if (commandeExistante != null) {
                resumeService.getLignesCommande().clear();

                // Récupération du client complet afin d'afficher ses informations
                ClientService clientService = new ClientService(this);
                Client clientComplet = clientService.recupererClientParId(commandeExistante.getIdClient());

                if (clientComplet != null) {
                    resumeService.setClient(clientComplet);
                } else {
                    // Si le client n'est pas trouvé
                    Client clientTmp = new Client();
                    clientTmp.setId(commandeExistante.getIdClient());
                    clientTmp.setNom(commandeExistante.getNomClient());
                    resumeService.setClient(clientTmp);
                }

                if (commandeExistante.getLignes() != null) {
                    resumeService.getLignesCommande().addAll(commandeExistante.getLignes());
                }
            }
        }

        // Processus de création d'une commande standard
        else {
            if (intent.hasExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE)) {
                Client client = (Client) intent.getSerializableExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE);
                resumeService.setClient(client);
            }
        }

        // Configuration de la liste
        adapter = new ArrayAdapter<LigneCommande>(this, R.layout.item_ligne_commande, resumeService.getLignesCommande()) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.item_ligne_commande, parent, false);
                }

                LigneCommande ligne = getItem(position);
                Article art = ligne.getArticle();

                TextView txtTitre = convertView.findViewById(R.id.txt_titre_ligne);
                TextView txtSousTitre = convertView.findViewById(R.id.txt_sous_titre_ligne);
                ImageView btnEdit = convertView.findViewById(R.id.btn_modifier_ligne);
                ImageView btnDelete = convertView.findViewById(R.id.btn_supprimer_ligne);

                txtTitre.setText(String.format(Locale.FRANCE, "%dx %s", ligne.getQuantite(), art.getLabel()));

                String detailsPrix;
                if (ligne.getPourcentageRemise() > 0) {
                    detailsPrix = String.format(Locale.FRANCE, "PU: %.2f€ - Remise: %d%% - Total: %.2f€",
                            ligne.getPrixUnitaire(), ligne.getPourcentageRemise(), ligne.getPrixTotalLigne());
                } else {
                    detailsPrix = String.format(Locale.FRANCE, "PU: %.2f€ - Total: %.2f€",
                            ligne.getPrixUnitaire(), ligne.getPrixTotalLigne());
                }
                txtSousTitre.setText(detailsPrix);

                // Si on est en mode Visualisation, alors on cache les boutons
                if (isModeVisualisation && !isModeModification) {
                    btnEdit.setVisibility(View.GONE);
                    btnDelete.setVisibility(View.GONE);
                } else {
                    btnEdit.setVisibility(View.VISIBLE);
                    btnDelete.setVisibility(View.VISIBLE);
                }

                // Action Supprimer
                btnDelete.setOnClickListener(v -> confirmerSuppressionLigne(position, art));

                // Action Modifier
                btnEdit.setOnClickListener(v -> {
                    Intent intentEdit = new Intent(ResumeCommandeActivite.this, ChoixArticleActivite.class);
                    intentEdit.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, resumeService.getClient());
                    intentEdit.putExtra("article_a_modifier", art);
                    intentEdit.putExtra("quantite_initiale", ligne.getQuantite());
                    intentEdit.putExtra("remise_initiale", ligne.getPourcentageRemise());
                    intentEdit.putExtra("est_modification", true);

                    // Si on est en édition de commande existante, on le signale
                    if (isModeModification && commandeExistante != null) {
                        intentEdit.putExtra("edition_commande_existante", true);
                        intentEdit.putExtra("commande_source", commandeExistante);
                    }
                    startActivity(intentEdit);
                });

                return convertView;
            }
        };
        listView.setAdapter(adapter);

        // Retour d'ajout ou de modification darticle
        if (intent.hasExtra(EXTRA_ARTICLE_AJOUTE)) {
            if (intent.hasExtra("commande_source")) {
                commandeExistante = (Commande) intent.getSerializableExtra("commande_source");
                // On restaure le mode modification car on a retrouvé notre commande
                isModeModification = true;
            }

            Article article = (Article) intent.getSerializableExtra(EXTRA_ARTICLE_AJOUTE);
            int quantite = intent.getIntExtra(EXTRA_QUANTITE_AJOUTEE, 1);
            int remise = intent.getIntExtra(EXTRA_REMISE_AJOUTEE, 0);

            String tmsSaisie = intent.getStringExtra(EXTRA_TMS_SAISIE);
            if (tmsSaisie == null){
                tmsSaisie = DateUtilitaire.getMaintenantDate();
            }

            boolean estRetourModif = intent.getBooleanExtra("retour_modification", false);

            String messageToast = "";

            if (estRetourModif) {
                resumeService.ajouterOuRemplacerLigne(article, quantite, remise, tmsSaisie);
                messageToast = "Article mis à jour.";
            } else if (resumeService.estArticleDejaPresent(article)) {
                // Sinon, si l'article existe déjà -> on affiche la boite de dialogue
                afficherBoiteDialogueCumul(article, quantite, remise, tmsSaisie);
                messageToast = null;
            }
            else {
                resumeService.ajouterOuRemplacerLigne(article, quantite, remise, tmsSaisie);
                messageToast = "Article ajouté à la commande.";
            }

            // Sauvegarde immédiate si on est en mode modification
            if (isModeModification && messageToast != null) {
                rafraichirInterface();
                sauvegarderModificationsImmediates();

                Toast.makeText(this, messageToast + " Vous pouvez revenir sur la liste.", Toast.LENGTH_LONG).show();
            } else if (messageToast != null) {
                // Cas création standard
                rafraichirInterface();
                Toast.makeText(this, messageToast, Toast.LENGTH_SHORT).show();
            }

            // Si on revient d'un ajout alors qu'on était en modification de commande
            if (intent.getBooleanExtra("edition_commande_existante", false)) {
                activerModeModification();
            }
        }

        afficherInfosClient();
        mettreAJourTotaux();
        mettreAJourBoutonsAction();
    }

    /**
     * Gère l'état des boutons (Visu vs Modif vs Création).
     */
    private void mettreAJourBoutonsAction() {
        btnGauche.setOnClickListener(null);
        btnDroite.setOnClickListener(null);

        if (isModeVisualisation && !isModeModification) {
            btnGauche.setVisibility(View.VISIBLE);
            btnGauche.setEnabled(true);
            btnGauche.setAlpha(1.0f);
            btnGauche.setText("Retour aux commandes");

            btnGauche.setBackgroundColor(getResources().getColor(R.color.gris_diviseur));
            btnGauche.setTextColor(getResources().getColor(R.color.noir));
            btnGauche.setOnClickListener(v -> finish());

            // Bouton Droite (Sauvegarder) -> Devient "Modifier" et prend toute la place
            btnDroite.setVisibility(View.VISIBLE);
            btnDroite.setText("Modifier la commande");
            btnDroite.setOnClickListener(v -> activerModeModification());

        } else if (isModeModification) {
            // Mode Modification
            btnGauche.setVisibility(View.VISIBLE);
            btnGauche.setEnabled(true);
            btnGauche.setAlpha(1.0f);
            btnGauche.setText("Retour aux commandes");
            btnGauche.setBackgroundColor(getResources().getColor(R.color.gris_texte));
            btnGauche.setOnClickListener(v -> finish());

            // Bouton Droite -> Devient "Ajouter un autre article"
            btnDroite.setVisibility(View.VISIBLE);
            btnDroite.setText("Ajouter un autre article");
            btnDroite.setOnClickListener(this::ajouterAutreArticle);

        } else {
            // Mode CRÉATION (Défaut)
            btnGauche.setVisibility(View.VISIBLE);
            btnGauche.setText(getString(R.string.commande_resume_btn_ajouter_autre_article));
            btnGauche.setOnClickListener(this::ajouterAutreArticle);

            btnDroite.setVisibility(View.VISIBLE);
            btnDroite.setText(getString(R.string.commande_resume_btn_sauvegarder));
            btnDroite.setOnClickListener(this::sauvegarderCommande);
        }
    }

    /**
     * Active le mode modification : réactive les listes et change les boutons.
     */
    private void activerModeModification() {
        isModeModification = true;

        mettreAJourBoutonsAction();
        adapter.notifyDataSetChanged(); // Pour faire apparaître les boutons poubelle/crayon
    }

    /**
     * Sauvegarde silencieuse et immédiate de l'état actuel de la commande dans le JSON.
     */
    private void sauvegarderModificationsImmediates() {
        if (commandeExistante != null) {
            commandeExistante.setLignes(resumeService.getLignesCommande());
            commandeExistante.setTotalTTC(resumeService.getPrixTotalCommande());

            boolean succes = commandeService.modifierCommandeLocal(commandeExistante);
            if (!succes) {
                Toast.makeText(this, "Erreur technique : Sauvegarde auto échouée", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * Affiche une boîte de dialogue demandant confirmation avant de supprimer une ligne.
     *
     * @param position position de l'article dans la liste.
     * @param article l'article concerné (pour affichage du nom).
     */
    private void confirmerSuppressionLigne(int position, Article article) {
        new AlertDialog.Builder(this)
                .setTitle("Suppression")
                .setMessage("Supprimer l'article \"" + article.getLabel() + "\" ?")
                .setPositiveButton("Supprimer", (dialog, which) -> {
                    resumeService.supprimerLigne(position);
                    rafraichirInterface();

                    if (isModeModification) {
                        sauvegarderModificationsImmediates();
                        Toast.makeText(this, "Article supprimé.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Article supprimé", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    /**
     * Affiche une boîte de dialogue pour gérer les doublons d'articles.
     * Permet à l'utilisateur de choisir entre :
     * <ul>
     * <li>Cumuler : Ajoute la nouvelle quantité à l'ancienne.</li>
     * <li>Remplacer : Écrase l'ancienne quantité par la nouvelle.</li>
     * </ul>
     *
     * @param article l'article ajouté.
     * @param nouvelleQuantite la quantité saisie.
     */
    private void afficherBoiteDialogueCumul(Article article, int nouvelleQuantite, int nouvelleRemise, String tmsSaisie) {
        new AlertDialog.Builder(this)
                .setTitle("Article déjà présent")
                .setMessage("Cet article est déjà dans le panier. Cumuler ou Remplacer ?")
                .setPositiveButton("Cumuler", (dialog, which) -> {
                    resumeService.cumulerQuantite(article, nouvelleQuantite, nouvelleRemise, tmsSaisie);
                    rafraichirInterface();
                    if (isModeModification) {
                        sauvegarderModificationsImmediates();
                        Toast.makeText(this, "Quantités mises à jour.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Remplacer", (dialog, which) -> {
                    resumeService.ajouterOuRemplacerLigne(article, nouvelleQuantite, nouvelleRemise, tmsSaisie);
                    rafraichirInterface();
                    if (isModeModification) {
                        sauvegarderModificationsImmediates();
                        Toast.makeText(this, "Article mis à jour.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Annuler", null)
                .show();
    }

    /**
     * Met à jour la liste visuelle et recalcule les totaux.
     * Doit être appelé après toute modification de la commande.
     */
    private void rafraichirInterface() {
        adapter.notifyDataSetChanged();
        mettreAJourTotaux();
    }

    /**
     * Remplit les champs textes avec les informations du client.
     */
    private void afficherInfosClient() {
        Client client = resumeService.getClient();
        if (client != null) {
            lblNomClient.setText(getString(R.string.commande_resume_partie_details_client_nom, client.getNom()));
            // Gérer les nulls pour éviter "null null" si on vient de la visu commande
            String adresse = client.getAdresse() != null ? client.getAdresse() : "";
            String ville = client.getVille() != null ? client.getVille() : "";

            lblAdresseClient.setText(getString(R.string.commande_resume_partie_details_client_adresse, client.getAdresse(), client.getVille()));
            lblTelClient.setText(getString(R.string.commande_resume_partie_details_client_tel, client.getTelephone()));
            lblMailClient.setText(getString(R.string.commande_resume_partie_details_client_mail, client.getMail()));
        }
    }

    /**
     * Calcule le nombre total d'articles et le prix total, puis met à jour l'affichage.
     */
    private void mettreAJourTotaux() {
        int nbArticles = resumeService.getNombreArticlesTotal();
        lblTotalArticles.setText(getString(R.string.commande_resume_nb_articles, nbArticles));

        double prixTotal = resumeService.getPrixTotalCommande();
        String prixFormate = String.format(Locale.FRANCE, "%.2f €", prixTotal);
        lblTotalPrix.setText(getString(R.string.commande_resume_total_commande, prixFormate));
    }

    /**
     * Action du bouton "Ajouter un autre article".
     * Redirige l'utilisateur vers la page de choix d'article en conservant le client.
     *
     * @param v La vue cliquée.
     */
    public void ajouterAutreArticle(View v) {
        // On retourne à la page précédente (Choix Article)
        // On repasse le client pour être sûr qu'il suive
        Intent intent = new Intent(this, ChoixArticleActivite.class);
        intent.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, resumeService.getClient());
        if (isModeModification && commandeExistante != null) {
            intent.putExtra("edition_commande_existante", true);
            intent.putExtra("commande_source", commandeExistante);
        }
        startActivity(intent);
    }

    /**
     * Action du bouton "Sauvegarder la commande".
     * <p>
     * Étapes :
     * 1. Vérifie que la commande contient des articles et qu'un client est associé.
     * 2. Appelle CommandeService pour persister la commande.
     * 3. En cas de succès, redirige vers l'accueil en nettoyant l'historique de navigation.
     * </p>
     *
     * @param v La vue cliquée.
     */
    public void sauvegarderCommande(View v) {
        if (resumeService.getLignesCommande().isEmpty()) {
            Toast.makeText(this, R.string.commande_resume_aucun_article_ajoute, Toast.LENGTH_LONG).show();
            return;
        }

        Client client = resumeService.getClient();
        if (client == null) {
            Toast.makeText(this, "Erreur : Aucun client sélectionné", Toast.LENGTH_LONG).show();
            return;
        }

        boolean succes = commandeService.sauvegarderNouvelleCommande(
                client,
                resumeService.getLignesCommande(),
                resumeService.getPrixTotalCommande()
        );

        if (succes) {
            Toast.makeText(this, "Commande créée !", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, AccueilActivite.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        } else {
        Toast.makeText(this, "Erreur lors de la sauvegarde JSON", Toast.LENGTH_LONG).show();
    }
    }
}