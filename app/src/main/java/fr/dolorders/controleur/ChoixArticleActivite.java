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

public class ChoixArticleActivite extends BaseActivite {

    private ListView listView;
    private ArrayAdapter<Article> adapter;
    private int selectedPosition = -1;

    // Champs de la zone détail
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
        // Titre de l'entête global (Header commun)
        configurerEntete(R.string.commande_choix_article_titre, R.mipmap.ic_caddie, true);

        // Liaison des vues
        listView = findViewById(R.id.listview_articles);
        inputQuantite = findViewById(R.id.input_quantite);
        inputPrixUnitaire = findViewById(R.id.input_prix_unitaire);
        inputPrixTotal = findViewById(R.id.input_prix_total);

        // --- 1. MOCK DATA (Articles de test) ---
        List<Article> mockArticles = new ArrayList<>();
        mockArticles.add(new Article("0101", "Bière IPA (500L)", 15.00));
        mockArticles.add(new Article("0202", "Coca-Cola (25cl)", 4.00));
        mockArticles.add(new Article("0303", "Jus de Pomme Bio", 6.50));
        mockArticles.add(new Article("0404", "Chips Nature", 2.00));
        mockArticles.add(new Article("0505", "Saucisson Sec", 8.90));

        // --- 2. ADAPTER ---
        adapter = new ArrayAdapter<Article>(this, R.layout.item_article_recherche, mockArticles) {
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
                    // Formatage du prix (ex: 15.00 €)
                    txtPrix.setText(String.format(Locale.FRANCE, "%.2f €", article.getPrix()));
                }

                // GESTION COULEUR RADIO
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

        // --- 3. CLIC SUR UNE LIGNE (Mise à jour du prix) ---
        listView.setOnItemClickListener((parent, view, position, id) -> {
            selectedPosition = position;
            adapter.notifyDataSetChanged();

            // Mise à jour des champs en bas
            Article selected = mockArticles.get(position);
            inputPrixUnitaire.setText(String.format(Locale.FRANCE, "%.2f €", selected.getPrix()));

            calculerTotal(); // On recalcule le total
        });

        // --- 4. CHANGEMENT DE QUANTITE (Recalcul automatique) ---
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

    // Méthode pour calculer Prix * Quantité
    private void calculerTotal() {
        if (selectedPosition == -1) return; // Si pas d'article sélectionné, on fait rien

        try {
            // 1. Récupérer le prix de l'article sélectionné
            Article article = adapter.getItem(selectedPosition);
            double prix = article.getPrix();

            // 2. Récupérer la quantité saisie (si vide, on met 0)
            String qteStr = inputQuantite.getText().toString();
            int qte = qteStr.isEmpty() ? 0 : Integer.parseInt(qteStr);

            // 3. Calcul
            double total = prix * qte;

            // 4. Affichage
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

        // Pour l'instant, on affiche juste un message
        // Plus tard, on passera à la vue "Résumé"
        Toast.makeText(this, "Article ajouté (Simulation)", Toast.LENGTH_SHORT).show();

        // Code pour aller vers le résumé (à décommenter plus tard)
        // Intent intent = new Intent(this, ResumeCommandeActivite.class);
        // startActivity(intent);
    }

    // =========================================================================
    // CLASSE TEMPORAIRE POUR TESTER SANS AVOIR LE FICHIER MODELE
    // A SUPPRIMER APRES LE MERGE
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