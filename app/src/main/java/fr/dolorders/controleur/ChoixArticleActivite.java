/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ChoixArticleActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;

/**
 * Activité permettant de sélectionner un article à ajouter dans la commande.
 * Gère une liste paginée d'articles et le calcul du prix total en fonction de la quantité et du
 * prix unitaire.
 * @author Xavier Taborda Rodrigo
 */
public class ChoixArticleActivite extends BaseActivite {

    // Client sélectionné à l'étape précédente
    private Client clientCommande;

    private ListView listView;
    private ArrayAdapter<Article> adapter;
    private int selectedPosition = -1;

    // Pagination du ListView contenant les articles
    private List<Article> toutLesArticles = new ArrayList<>();
    private List<Article> articlesAffiches = new ArrayList<>();
    private int pageActuelle = 0;
    private final int ARTICLES_PAR_PAGE = 16;
    private TextView txtPagination;
    private Button btnPrecedent,
                   btnSuivant;

    // Champs de la zone détail de l'article
    private EditText inputQuantite;
    private EditText inputPrixUnitaire;
    private EditText inputPrixTotal;

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_article;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_choix_article_titre, R.mipmap.ic_caddie, true);

        // Récupération du client transmis
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE)) {
            clientCommande = (Client) intent.getSerializableExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE);

            // Message de Debug
            if (clientCommande != null) {
                Toast.makeText(this, "Client chargé : " + clientCommande.getNom(), Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Erreur : Aucun client sélectionné", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        listView = findViewById(R.id.listview_articles);
        inputQuantite = findViewById(R.id.input_quantite);
        inputPrixUnitaire = findViewById(R.id.input_prix_unitaire);
        inputPrixTotal = findViewById(R.id.input_prix_total);
        txtPagination = findViewById(R.id.txt_pagination);
        btnPrecedent = findViewById(R.id.btn_page_precedente);
        btnSuivant = findViewById(R.id.btn_page_suivante);

        // Articles de test
        genererArticlesTest();

        // Configuration de l'adapter qui est lié à la liste 'articlesAffiches' (changeant à chaque page)
        adapter = new ArrayAdapter<Article>(this, R.layout.item_article_recherche, articlesAffiches) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.item_article_recherche, parent, false);
                }

                Article article = getItem(position);

                TextView txtLibelle = convertView.findViewById(R.id.col_libelle);
                TextView txtPrix = convertView.findViewById(R.id.col_prix);
                RadioButton radio = convertView.findViewById(R.id.radio_selection);

                if (article != null) {
                    txtLibelle.setText(article.getLabel());
                    txtPrix.setText(String.format(Locale.FRANCE, "%.2f €", article.getPrix()));
                }

                // Gestion de la selection et de la couleur du radio
                if (position == selectedPosition) {
                    radio.setChecked(true);
                    radio.setButtonTintList(ColorStateList.valueOf(getResources().getColor(R.color.commande_choix_client_vert_radio))); // Vert
                } else {
                    radio.setChecked(false);
                    radio.setButtonTintList(ColorStateList.valueOf(Color.LTGRAY)); // Gris
                }

                convertView.setBackgroundColor(getResources().getColor(R.color.background_screen));
                return convertView;
            }
        };
        listView.setAdapter(adapter);

        // Afficher la première page
        miseAJourPagination();

        // Gestion du clic sur une ligne qui met à jour les lignes de prix
        listView.setOnItemClickListener((parent, view, position, id) -> {
            selectedPosition = position;
            adapter.notifyDataSetChanged();

            Article selected = articlesAffiches.get(position);
            inputPrixUnitaire.setText(String.format(Locale.FRANCE, "%.2f €", selected.getPrix()));
            calculerTotal();
        });

        // Changement de quantité de l'article (Recalcul du total)
        // Utilisation d'un TextWatcher pour recalculer le total en temps réel
        inputQuantite.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                calculerTotal();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    /**
     * Génère des articles factices pour tester la pagination.
     */
    private void genererArticlesTest() {
        toutLesArticles.clear();
        // Génération de 40 articles pour avoir 3 pages
        for (int i = 1; i <= 40; i++) {
            double prix = 5.0 + (i * 0.5);
            toutLesArticles.add(new Article(String.format("%04d", i), "Article Test N°" + i, prix));
        }
    }

    /**
     * Gère l'affichage de la pagination :
     * 1. Calcule les articles à afficher pour la page actuelle.
     * 2. Met à jour la liste de l'adapter.
     * 3. Met à jour les boutons (Actif/Inactif) et le numéro de page.
     */
    private void miseAJourPagination() {
        int debut = pageActuelle * ARTICLES_PAR_PAGE;
        int fin = Math.min(debut + ARTICLES_PAR_PAGE, toutLesArticles.size());

        articlesAffiches.clear();
        if (debut < toutLesArticles.size()) {
            for (int i = debut; i < fin; i++) {
                articlesAffiches.add(toutLesArticles.get(i));
            }
        }

        // Réinitialiser la sélection car la liste a changé
        selectedPosition = -1;
        inputPrixUnitaire.setText("");
        inputPrixTotal.setText("");
        adapter.notifyDataSetChanged();

        // Mise à jour des textes et boutons
        int totalPages = (int) Math.ceil((double) toutLesArticles.size() / ARTICLES_PAR_PAGE);
        if (totalPages == 0) totalPages = 1;

        txtPagination.setText(String.format("Page %d / %d", (pageActuelle + 1), totalPages));

        // Griser les boutons si nécessaire
        btnPrecedent.setEnabled(pageActuelle > 0);
        btnPrecedent.setAlpha(pageActuelle > 0 ? 1.0f : 0.5f);

        boolean aPageSuivante = (pageActuelle + 1) < totalPages;
        btnSuivant.setEnabled(aPageSuivante);
        btnSuivant.setAlpha(aPageSuivante ? 1.0f : 0.5f);
    }

    // --- Méthodes liées aux boutons XML servant à naviguer dans les pages ---
    public void pagePrecedente(View v) {
        if (pageActuelle > 0) {
            pageActuelle--;
            miseAJourPagination();
        }
    }

    public void pageSuivante(View v) {
        int totalPages = (int) Math.ceil((double) toutLesArticles.size() / ARTICLES_PAR_PAGE);
        if (pageActuelle < totalPages - 1) {
            pageActuelle++;
            miseAJourPagination();
        }
    }

    /**
     * Calcule le prix total (Prix Unitaire * Quantité) et met à jour le champ.
     */
    private void calculerTotal() {
        if (selectedPosition == -1) return; // Si pas d'article sélectionné, on fait rien

        try {
            Article article = adapter.getItem(selectedPosition);
            double prix = article.getPrix();
            String qteStr = inputQuantite.getText().toString();
            int qte = qteStr.isEmpty() ? 0 : Integer.parseInt(qteStr);

            double total = prix * qte;

            inputPrixTotal.setText(String.format(Locale.FRANCE, "%.2f €", total));
        } catch (Exception e) {
            inputPrixTotal.setText("0.00 €");
        }
    }

    public void retourEtapePrecedente(View v) {
        finish();
    }

    public void ajouterArticleAuPanier(View v) {
        if (selectedPosition == -1) {
            Toast.makeText(this, "Veuillez sélectionner un article", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Article ajouté (Simulation)", Toast.LENGTH_SHORT).show();
    }

    // =========================================================================
    // CLASSE TEMPORAIRE POUR TESTER SANS AVOIR LE FICHIER DEFINISSANT L'OBJET ARTICLE
    // =========================================================================
    public static class Article {
        private String id;
        private String label;
        private double prix;

        public Article(String id, String label, double prix) {
            this.id = id;
            this.label = label;
            this.prix = prix;
        }

        public String getLabel() { return label; }
        public double getPrix() { return prix; }
    }
}