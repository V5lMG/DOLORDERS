/*
 * ResumeCommandeActivite.java
 */
package fr.dolorders.controleur;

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
import fr.dolorders.modele.service.ResumeCommandeService;
import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.LigneCommande;

/**
 * Activité finale du processus de création d'une commande :
 * Résumé, Modification et Validation.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ResumeCommandeActivite extends BaseActivite {

    // Clés pour récupérer les données de l'activité précédente
    public static final String EXTRA_ARTICLE_AJOUTE = "article_ajoute";
    public static final String EXTRA_QUANTITE_AJOUTEE = "quantite_ajoutee";

    // Modèle
    private ResumeCommandeService service;
    private ArrayAdapter<LigneCommande> adapter;

    private TextView lblNomClient,
            lblAdresseClient,
            lblTelClient,
            lblMailClient;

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

        service = new ResumeCommandeService();

        lblNomClient = findViewById(R.id.lbl_client_nom);
        lblAdresseClient = findViewById(R.id.lbl_client_adresse);
        lblTelClient = findViewById(R.id.lbl_client_tel);
        lblMailClient = findViewById(R.id.lbl_client_mail);

        listView = findViewById(R.id.listview_resume_commande);
        lblTotalArticles = findViewById(R.id.lbl_total_articles);
        lblTotalPrix = findViewById(R.id.lbl_total_prix);

        Intent intent = getIntent();

        // Récupération du Client
        if (intent.hasExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE)) {
            Client client = (Client) intent.getSerializableExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE);
            service.setClient(client);
        }

        // Récupération de l'Article
        if (intent.hasExtra(EXTRA_ARTICLE_AJOUTE)) {
            Article article = (Article) intent.getSerializableExtra(EXTRA_ARTICLE_AJOUTE);
            int quantite = intent.getIntExtra(EXTRA_QUANTITE_AJOUTEE, 1);

            service.ajouterOuMettreAJourLigne(article, quantite);
        }

        afficherInfosClient();

        // Configuration de la liste
        adapter = new ArrayAdapter<LigneCommande>(this, R.layout.item_ligne_commande, service.getLignesCommande()) {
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
                txtSousTitre.setText(String.format(Locale.FRANCE, "Prix unitaire : %.2f€ - Prix total : %.2f€",
                        art.getPrix(), ligne.getPrixTotalLigne()));

                ImageView btnEdit = convertView.findViewById(R.id.btn_modifier_ligne);
                ImageView btnDelete = convertView.findViewById(R.id.btn_supprimer_ligne);

                // Action Supprimer
                btnDelete.setOnClickListener(v -> {
                    service.supprimerLigne(position);
                    adapter.notifyDataSetChanged();
                    mettreAJourTotaux();
                    Toast.makeText(getContext(), "Article supprimé", Toast.LENGTH_SHORT).show();
                });

                // Action Modifier
                btnEdit.setOnClickListener(v -> {
                    Intent intentEdit = new Intent(ResumeCommandeActivite.this, ChoixArticleActivite.class);

                    // On repasse le client (pour ne pas le perdre)
                    intentEdit.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, service.getClient());

                    // On passe l'article à modifier (L'objet Article complet)
                    intentEdit.putExtra("article_a_modifier", art);

                    // On passe la quantité actuelle
                    intentEdit.putExtra("quantite_initiale", ligne.getQuantite());

                    startActivity(intentEdit);
                });

                return convertView;
            }
        };
        listView.setAdapter(adapter);

        // 4. Calcul initial
        mettreAJourTotaux();
    }

    private void afficherInfosClient() {
        Client client = service.getClient();
        if (client != null) {
            lblNomClient.setText(getString(R.string.commande_resume_partie_details_client_nom, client.getNom()));
            lblAdresseClient.setText(getString(R.string.commande_resume_partie_details_client_adresse, client.getAdresse(), client.getVille()));
            lblTelClient.setText(getString(R.string.commande_resume_partie_details_client_tel, client.getTelephone()));
            lblMailClient.setText(getString(R.string.commande_resume_partie_details_client_mail, client.getMail()));
        }
    }

    private void mettreAJourTotaux() {
        int nbArticles = service.getNombreArticlesTotal();
        lblTotalArticles.setText(getString(R.string.commande_resume_nb_articles, nbArticles));

        double prixTotal = service.getPrixTotalCommande();
        String prixFormate = String.format(Locale.FRANCE, "%.2f €", prixTotal);
        lblTotalPrix.setText(getString(R.string.commande_resume_total_commande, prixFormate));
    }

    public void ajouterAutreArticle(View v) {
        // On retourne à la page précédente (Choix Article)
        // On repasse le client pour être sûr qu'il suive
        Intent intent = new Intent(this, ChoixArticleActivite.class);
        intent.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, service.getClient());
        startActivity(intent);
    }

    public void sauvegarderCommande(View v) {
        // TODO: Logique de sauvegarde dans le fichier JSON (Prochaine étape)
        Toast.makeText(this, "Sauvegarde non implémentée", Toast.LENGTH_SHORT).show();
    }
}