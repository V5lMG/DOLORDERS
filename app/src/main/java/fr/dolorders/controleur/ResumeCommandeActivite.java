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

import java.util.Locale;

import fr.dolorders.R;
import fr.dolorders.modele.service.CommandeService;
import fr.dolorders.modele.service.ResumeCommandeService;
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

    // Modèles
    private ResumeCommandeService resumeService;
    private CommandeService commandeService;

    private ArrayAdapter<LigneCommande> adapter;

    private TextView lblNomClient,
            lblAdresseClient,
            lblTelClient,
            lblMailClient,
            aucunArticle;



    private ListView listView;
    private TextView lblTotalArticles,
            lblTotalPrix;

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

        listView.setEmptyView(aucunArticle);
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

                txtTitre.setText(String.format(Locale.FRANCE, "%dx %s", ligne.getQuantite(), art.getLabel()));

                if (ligne.getPourcentageRemise() > 0) {
                    txtSousTitre.setText(String.format(Locale.FRANCE, "Prix unitaire : %.2f€ - Remise : %d%% - Prix total : %.2f€",
                            ligne.getPrixUnitaire(),
                            ligne.getPourcentageRemise(), // int
                            ligne.getPrixTotalLigne()));
                } else {
                    txtSousTitre.setText(String.format(Locale.FRANCE, "Prix unitaire : %.2f€ - Prix total: %.2f€",
                            ligne.getPrixUnitaire(), ligne.getPrixTotalLigne()));
                }

                ImageView btnEdit = convertView.findViewById(R.id.btn_modifier_ligne);
                ImageView btnDelete = convertView.findViewById(R.id.btn_supprimer_ligne);

                // Action Supprimer
                btnDelete.setOnClickListener(v -> confirmerSuppressionLigne(position, art));

                // Action Modifier
                btnEdit.setOnClickListener(v -> {
                    Intent intentEdit = new Intent(ResumeCommandeActivite.this, ChoixArticleActivite.class);
                    intentEdit.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, resumeService.getClient());
                    intentEdit.putExtra("article_a_modifier", art);
                    intentEdit.putExtra("quantite_initiale", ligne.getQuantite());
                    intentEdit.putExtra("remise_initiale", ligne.getPourcentageRemise());

                    // On signale que l'on est en mode modification afin de ne pas afficher la pop up "Article déjà saisi"
                    intentEdit.putExtra("est_modification", true);
                    startActivity(intentEdit);
                });

                return convertView;
            }
        };
        listView.setAdapter(adapter);

        Intent intent = getIntent();

        // Client
        if (intent.hasExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE)) {
            Client client = (Client) intent.getSerializableExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE);
            resumeService.setClient(client);
        }

        // Article (Ajout ou modif)
        if (intent.hasExtra(EXTRA_ARTICLE_AJOUTE)) {
            Article article = (Article) intent.getSerializableExtra(EXTRA_ARTICLE_AJOUTE);
            int quantite = intent.getIntExtra(EXTRA_QUANTITE_AJOUTEE, 1);
            int remise = intent.getIntExtra(EXTRA_REMISE_AJOUTEE, 0);

            String tmsSaisie = intent.getStringExtra(EXTRA_TMS_SAISIE);
            if (tmsSaisie == null){
                tmsSaisie = DateUtilitaire.getMaintenantDate();
            }

            boolean estRetourModif = intent.getBooleanExtra("retour_modification", false);

            if (estRetourModif) {
                resumeService.ajouterOuRemplacerLigne(article, quantite, remise, tmsSaisie);
                rafraichirInterface();
                Toast.makeText(this, "Ligne modifiée", Toast.LENGTH_SHORT).show();
            }
            // Sinon, si l'article existe déjà -> on affiche la boite de dialogue
            else if (resumeService.estArticleDejaPresent(article)) {
                afficherBoiteDialogueCumul(article, quantite, remise, tmsSaisie);
            }
            // Sinon (nouvel article) -> on ajoute direct
            else {
                resumeService.ajouterOuRemplacerLigne(article, quantite, remise, tmsSaisie);
                rafraichirInterface();
            }
        }

        afficherInfosClient();
        mettreAJourTotaux();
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
                .setMessage("Voulez-vous vraiment supprimer l'article \"" + article.getLabel() + "\" ?")
                .setPositiveButton("Supprimer", (dialog, which) -> {
                    resumeService.supprimerLigne(position);
                    rafraichirInterface();
                    Toast.makeText(this, "Article supprimé", Toast.LENGTH_SHORT).show();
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
                .setMessage("L'article \"" + article.getLabel() + "\" est déjà dans votre panier.\n\nVoulez-vous cumuler la quantité ou remplacer l'ancienne ?\n\n")
                .setPositiveButton("Cumuler", (dialog, which) -> {
                    resumeService.cumulerQuantite(article, nouvelleQuantite, nouvelleRemise, tmsSaisie);
                    rafraichirInterface();
                    Toast.makeText(this, "Quantités cumulées", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Remplacer", (dialog, which) -> {
                    resumeService.ajouterOuRemplacerLigne(article, nouvelleQuantite, nouvelleRemise, tmsSaisie);
                    rafraichirInterface();
                    Toast.makeText(this, "Quantité remplacée", Toast.LENGTH_SHORT).show();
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

        // Lancement de la sauvegarde
        boolean succes = commandeService.sauvegarderNouvelleCommande(
                client,
                resumeService.getLignesCommande(),
                resumeService.getPrixTotalCommande()
        );

        if (succes) {
            // Succès : On affiche un message et on retourne à l'accueil
            Toast.makeText(this, "Commande sauvegardée localement !", Toast.LENGTH_LONG).show();

            Intent intent = new Intent(this, AccueilActivite.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "Erreur lors de la sauvegarde JSON", Toast.LENGTH_LONG).show();
        }
    }
}