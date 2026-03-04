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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.service.ChoixArticleService;
import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Activité permettant de sélectionner un article à ajouter dans la commande.
 * Gère une liste paginée d'articles et le calcul du prix total en fonction de la quantité et du
 * prix unitaire.
 * @author Xavier Taborda Rodrigo
 */
public class ChoixArticleActivite extends BaseActivite {

    // Client sélectionné à l'étape précédente
    private Client clientCommande;

    // Liste et Pagination
    private ListView listView;
    private ArrayAdapter<Article> adapter;
    private Article articleSelectionne;

    // Le Modèle
    private ChoixArticleService service;

    private TextView txtTitrePage,
                     txtTitreEntete;
    private TextView bandeauErreur;

    // Logique du tri
    private String colonneTriActuelle = "LIBELLE";
    private boolean triAscendant = true;
    private TextView headerLibelle,
                     headerPrix;

    // Pagination du ListView contenant les articles
    private List<Article> articlesAffiches = new ArrayList<>();
    private int pageActuelle = 0;
    private TextView txtPagination;
    private Button btnPrecedent,
                   btnSuivant;

    // Champs de la zone détail de l'article
    private EditText inputQuantite,
                     inputRemise,
                     inputPrixUnitaire,
                     inputPrixTotal;

    // Filtres
    private TextInputEditText inputRechercheArticle;
    private TextInputEditText inputRechercheId;

    private MaterialButton btnAjouter;

    private TextView emptyViewArticles;

    private Commande commandeEnCoursEdition = null;

    private boolean isModeModificationLigne = false;

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_article;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_choix_article_titre, R.drawable.ic_caddie, true);

        service = new ChoixArticleService(this);
        articleSelectionne = null;

        // Récupération du client transmis
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE)) {
            clientCommande = (Client) intent.getSerializableExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE);
        }

        txtTitreEntete = findViewById(R.id.page_titre);

        if (txtTitreEntete != null) {
            String titreComplet = getString(R.string.commande_choix_article_titre, clientCommande.getNom());
            txtTitreEntete.setText(titreComplet);
        }

        listView = findViewById(R.id.listview_articles);
        inputQuantite = findViewById(R.id.input_quantite);
        inputPrixUnitaire = findViewById(R.id.input_prix_unitaire);
        inputPrixTotal = findViewById(R.id.input_prix_total);
        txtPagination = findViewById(R.id.txt_pagination);
        btnPrecedent = findViewById(R.id.btn_page_precedente);
        btnSuivant = findViewById(R.id.btn_page_suivante);
        inputRechercheArticle = findViewById(R.id.input_recherche_article);
        inputRechercheId = findViewById(R.id.input_recherche_id);
        headerLibelle = findViewById(R.id.header_libelle);
        headerPrix = findViewById(R.id.header_prix);
        btnAjouter = findViewById(R.id.btn_ajouter_article);
        txtTitrePage = findViewById(R.id.txt_titre_page);
        bandeauErreur = findViewById(R.id.bandeau_erreur);
        emptyViewArticles = findViewById(R.id.aucun_article_trouve);
        inputRemise = findViewById(R.id.input_remise);

        listView.setEmptyView(emptyViewArticles);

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
                    double prixDouble = service.getPrixArticle(article);
                    txtPrix.setText(String.format(Locale.FRANCE, "%.2f €", prixDouble));
                }

                boolean estSelectionne = false;
                if (article != null && articleSelectionne != null) {
                    if (article.getId().equals(articleSelectionne.getId())) {
                        estSelectionne = true;
                    }
                }

                // Gestion de la selection et de la couleur du radio
                if (estSelectionne) {
                    radio.setChecked(true);
                    radio.setButtonTintList(ColorStateList.valueOf(getResources().getColor(R.color.commande_choix_client_vert_radio)));
                } else {
                    radio.setChecked(false);
                    radio.setButtonTintList(ColorStateList.valueOf(Color.LTGRAY));
                }
                convertView.setBackgroundColor(getResources().getColor(R.color.background_screen));
                return convertView;
            }
        };
        miseAJourMessageVide();
        listView.setAdapter(adapter);

        // Gestion du clic sur une ligne qui met à jour les lignes de prix
        listView.setOnItemClickListener((parent, view, position, id) -> {
            articleSelectionne = adapter.getItem(position);
            cacherErreur();
            adapter.notifyDataSetChanged();

            if (articleSelectionne != null) {
                double prixDouble = service.getPrixArticle(articleSelectionne);
                inputPrixUnitaire.setText(String.format(Locale.FRANCE, "%.2f €", prixDouble));
                calculerTotal();
            }
        });

        // Changement de quantité de l'article (Recalcul du total)
        // Utilisation d'un TextWatcher pour recalculer le total en temps réel
        inputQuantite.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                cacherErreur();
                calculerTotal();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        inputRemise.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                try {
                    String val = s.toString();
                    if(!val.isEmpty()) {
                        int r = Integer.parseInt(val);
                        if (r > 100) {
                            inputRemise.setError("Max 100%");
                        }
                    }
                } catch(Exception e) {}
                cacherErreur();
                calculerTotal();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Modification d'un article ajouté à une commande
        // L'article souhaitant être modifié doit être sélectionné par défaut lors du retour sur cette page
        if (intent.hasExtra("article_a_modifier")) {
            isModeModificationLigne = true;

            Article articleAModifier = (Article) intent.getSerializableExtra("article_a_modifier");
            int qteInitiale = intent.getIntExtra("quantite_initiale", 1);
            int remiseInitiale = intent.getIntExtra("remise_initiale", 0);

            btnAjouter.setText(R.string.commande_choix_article_btn_modifier);

            articleSelectionne = articleAModifier;

            inputQuantite.setText(String.valueOf(qteInitiale));
            inputRemise.setText(String.valueOf(remiseInitiale));
            double prixDouble = service.getPrixArticle(articleAModifier);
            inputPrixUnitaire.setText(String.format(Locale.FRANCE, "%.2f €", prixDouble));
            calculerTotal();

            articlesAffiches.clear();
            articlesAffiches.add(articleAModifier);
            adapter.notifyDataSetChanged();

            // On cache la pagination pour empêcher de changer de page
            txtPagination.setVisibility(View.GONE);
            btnPrecedent.setVisibility(View.GONE);
            btnSuivant.setVisibility(View.GONE);

            // On grise les barres de recherche pour bloquer le changement d'article
            inputRechercheArticle.setEnabled(false);
            inputRechercheId.setEnabled(false);
        } else {
            // Tri des articles
            service.trierArticles("LIBELLE", true);
            mettreAJourIconesTri();
            miseAJourPagination();
        }

        if (intent.hasExtra("commande_source")) {
            commandeEnCoursEdition = (Commande) intent.getSerializableExtra("commande_source");
        }
    }

    // Méthodes pour le bandeau d'erreur
    private void afficherErreurGlobal(String message) {
        bandeauErreur.setBackgroundResource(R.drawable.bg_bandeau_erreur);
        bandeauErreur.setText(message);

        txtTitrePage.setVisibility(View.GONE);
        bandeauErreur.setVisibility(View.VISIBLE);
    }

    private void cacherErreur() {
        if (bandeauErreur.getVisibility() == View.VISIBLE) {
            bandeauErreur.setVisibility(View.GONE);
            txtTitrePage.setVisibility(View.VISIBLE);
        }
    }

    public void trierParLibelle(View v) {
        // Si on est mode modification on empêche le tri de s'exécuter
        if (isModeModificationLigne) return;

        appliquerTri("LIBELLE");
    }

    public void trierParPrix(View v) {
        // Si on est mode modification on empêche le tri de s'exécuter
        if (isModeModificationLigne) return;

        appliquerTri("PRIX");
    }

    private void appliquerTri(String nouvelleColonne) {
        if (colonneTriActuelle.equals(nouvelleColonne)) {
            triAscendant = !triAscendant;
        } else {
            colonneTriActuelle = nouvelleColonne;
            triAscendant = true;
        }

        service.trierArticles(colonneTriActuelle, triAscendant);
        pageActuelle = 0;
        miseAJourPagination();
        mettreAJourIconesTri();
    }

    private void mettreAJourIconesTri() {
        headerLibelle.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerPrix.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);

        int icone = triAscendant ? R.drawable.ic_fleche_haut : R.drawable.ic_fleche_bas;

        if ("LIBELLE".equals(colonneTriActuelle)) {
            headerLibelle.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        } else if ("PRIX".equals(colonneTriActuelle)) {
            headerPrix.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        }
    }

    /**
     * Méthode appelée par le bouton Loupe (défini dans le XML par onClick).
     * 1. Lit les champs
     * 2. Demande au modèle de filtrer
     * 3. Revient page 0 et rafraîchit
     */
    public void rechercherArticles(View v) {
        // Si on est en mode modification,
        // on empêche la recherche de s'exécuter.
        if (isModeModificationLigne) {
            return;
        }

        String libelle = "";
        if (inputRechercheArticle.getText() != null) {
            libelle = inputRechercheArticle.getText().toString();
        }

        String id = "";
        if (inputRechercheId.getText() != null) {
            id = inputRechercheId.getText().toString();
        }

        // Le service met à jour sa liste interne "articlesFiltres"
        service.filtrerArticles(libelle, id);

        // Après avoir filtré, on réapplique le tri actuel
        service.trierArticles(colonneTriActuelle, triAscendant);

        articleSelectionne = null;
        inputPrixUnitaire.setText("");
        inputPrixTotal.setText("");


        pageActuelle = 0;
        miseAJourMessageVide();
        miseAJourPagination();

        // Feedback si aucun résultat
        if (service.getNombreTotalPages() == 1 && articlesAffiches.isEmpty()) {
            Toast.makeText(this, "Aucun article trouvé", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Définit le texte du message vide selon l'état des données.
     */
    private void miseAJourMessageVide() {
        if (service.estBaseArticlesVide()) {
            emptyViewArticles.setText(R.string.liste_vide_article_base_vide);
        } else {
            emptyViewArticles.setText(R.string.liste_vide_article_recherche);
        }
    }

    /**
     * Méthode appelée par le bouton Croix (défini dans le XML par onClick).
     * Vide les champs de recherche et réinitialise la liste complète.
     */
    public void effacerFiltres(View v) {
        // Si on est en mode modification, on empêche l'effacement.
        if (isModeModificationLigne) {
            return;
        }

        inputRechercheArticle.setText("");
        inputRechercheId.setText("");

        // Relance la recherche avec des champs vides -> affiche tout
        rechercherArticles(v);
    }

    /**
     * Gère l'affichage de la pagination :
     * 1. Calcule les articles à afficher pour la page actuelle.
     * 2. Met à jour la liste de l'adapter.
     * 3. Met à jour les boutons (Actif/Inactif) et le numéro de page.
     */
    private void miseAJourPagination() {
        // Le Contrôleur demande au Modèle la liste pour la page courante
        List<Article> nouvellePage = service.getArticlesPourPage(pageActuelle);
        articlesAffiches.clear();
        articlesAffiches.addAll(nouvellePage);

        adapter.notifyDataSetChanged();

        // Mise à jour des textes et boutons
        int totalPages = service.getNombreTotalPages();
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
        int totalPages = service.getNombreTotalPages();
        if (pageActuelle < totalPages - 1) {
            pageActuelle++;
            miseAJourPagination();
        }
    }

    /**
     * Calcule le prix total (Prix Unitaire * Quantité) et met à jour le champ.
     */
    private void calculerTotal() {
        if (articleSelectionne == null){
            return;
        }
        try {
            double total = service.calculerTotal(articleSelectionne, inputQuantite.getText().toString(), inputRemise.getText().toString());
            inputPrixTotal.setText(String.format(Locale.FRANCE, "%.2f €", total));
        } catch (Exception e) {
            inputPrixTotal.setText("0.00 €");
        }
    }

    public void retourEtapePrecedente(View v) {
        finish();
    }

    public void ajouterArticleAuPanier(View v) {
        if (articleSelectionne == null) {
            Toast.makeText(this, "Veuillez sélectionner un article", Toast.LENGTH_SHORT).show();
            return;
        }

        String qteStr = inputQuantite.getText().toString();
        // Vérifier champ vide
        if (qteStr.isEmpty()) {
            afficherErreurGlobal(getString(R.string.erreur_quantite_vide));
            return;
        }

        int qte = qteStr.isEmpty() ? 1 : Integer.parseInt(qteStr);
        if (qte <= 0) {
            afficherErreurGlobal(getString(R.string.erreur_quantite_nulle));
            return;
        }

        String remiseStr = inputRemise.getText().toString();
        int remise = 0;
        if (!remiseStr.isEmpty()) {
            try {
                remise = Integer.parseInt(remiseStr);
            } catch (NumberFormatException e) {
                afficherErreurGlobal("Format de remise invalide");
                return;
            }
        }

        Intent intent = new Intent(this, ResumeCommandeActivite.class);
        intent.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, clientCommande);
        intent.putExtra(ResumeCommandeActivite.EXTRA_ARTICLE_AJOUTE, articleSelectionne);
        intent.putExtra(ResumeCommandeActivite.EXTRA_QUANTITE_AJOUTEE, qte);
        intent.putExtra(ResumeCommandeActivite.EXTRA_REMISE_AJOUTEE, remise);
        intent.putExtra(ResumeCommandeActivite.EXTRA_TMS_SAISIE, DateUtilitaire.getMaintenantDate());

        if (getIntent().hasExtra("est_modification")) {
            intent.putExtra("retour_modification", true);
        }

        if (commandeEnCoursEdition != null) {
            intent.putExtra("commande_source", commandeEnCoursEdition);
            intent.putExtra("edition_commande_existante", true);
            // On nettoie la pile
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        }

        startActivity(intent);
    }
}