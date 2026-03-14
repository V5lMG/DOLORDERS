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
 *
 * @author Xavier Taborda Rodrigo
 */
public class ChoixArticleActivite extends BaseActivite {

    /** Client sélectionné pour la commande en cours */
    private Client clientCommande;

    /** Widget liste affichant les articles disponibles */
    private ListView listView;

    /** Adaptateur pour la gestion des articles dans la liste */
    private ArrayAdapter<Article> adapter;

    /** Article actuellement sélectionné par l'utilisateur */
    private Article articleSelectionne;

    /** Service gérant la logique métier liée aux articles */
    private ChoixArticleService service;

    /** Widget texte affichant le titre de la page */
    private TextView txtTitrePage;

    /** Widget texte affichant le titre dans la zone d'entête */
    private TextView txtTitreEntete;

    /** Widget texte affichant les messages d'erreur critiques */
    private TextView bandeauErreur;

    /** Identifiant de la colonne sur laquelle porte le tri actuel */
    private String colonneTriActuelle = "LIBELLE";

    /** Sens du tri actuel (croissant par défaut) */
    private boolean triAscendant = true;

    /** En-tête de colonne cliquable pour le tri par libellé */
    private TextView headerLibelle;

    /** En-tête de colonne cliquable pour le tri par prix */
    private TextView headerPrix;

    /** Liste des articles affichés dans la page courante */
    private List<Article> articlesAffiches = new ArrayList<>();

    /** Numéro de la page actuellement consultée */
    private int pageActuelle = 0;

    /** Widget texte affichant les informations de pagination */
    private TextView txtPagination;

    /** Bouton de navigation vers la page précédente */
    private Button btnPrecedent;

    /** Bouton de navigation vers la page suivante */
    private Button btnSuivant;

    /** Champ de saisie pour la quantité souhaitée */
    private EditText inputQuantite;

    /** Champ de saisie pour le pourcentage de remise */
    private EditText inputRemise;

    /** Champ d'affichage du prix unitaire de l'article */
    private EditText inputPrixUnitaire;

    /** Champ d'affichage du prix total de la ligne */
    private EditText inputPrixTotal;

    /** Champ de saisie pour le filtrage par libellé */
    private TextInputEditText inputRechercheArticle;

    /** Champ de saisie pour le filtrage par ID */
    private TextInputEditText inputRechercheId;

    /** Bouton d'action pour valider l'ajout au panier */
    private MaterialButton btnAjouter;

    /** Widget affiché lorsque la recherche ne donne aucun résultat */
    private TextView emptyViewArticles;

    /** Objet commande si l'activité est ouverte depuis la modification
     *  d'une commande existante */
    private Commande commandeEnCoursEdition = null;

    /** Indicateur du mode modification d'une ligne de commande */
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

        Intent intent = getIntent();
        if (intent != null && intent.hasExtra(getString(R.string.choix_article_extra_client))) {
            clientCommande = (Client) intent.getSerializableExtra(getString(R.string.choix_article_extra_client));
        }

        initialiserVues();
        configurerAdapter();
        configurerEcouteurs();
        gererModeModification(intent);

        if (intent.hasExtra(getString(R.string.choix_article_extra_commande_source))) {
            commandeEnCoursEdition = (Commande) intent.getSerializableExtra(getString(R.string.choix_article_extra_commande_source));
        }
    }

    /**
     * Initialise les composants graphiques et les libellés.
     */
    private void initialiserVues() {
        txtTitreEntete = findViewById(R.id.page_titre);
        if (txtTitreEntete != null && clientCommande != null) {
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
    }

    /**
     * Configure l'adaptateur de la ListView d'articles.
     */
    private void configurerAdapter() {
        adapter = new ArrayAdapter<Article>(this, R.layout.item_article_recherche, articlesAffiches) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View vue = convertView != null ? convertView : getLayoutInflater().inflate(R.layout.item_article_recherche, parent, false);
                mettreAJourItemVue(vue, getItem(position));
                return vue;
            }
        };
        miseAJourMessageVide();
        listView.setAdapter(adapter);
    }

    /**
     * Met à jour graphiquement une ligne de la liste d'articles.
     * @param vue Vue de la ligne.
     * @param article Objet article concerné.
     */
    private void mettreAJourItemVue(View vue, Article article) {
        TextView txtLibelle = vue.findViewById(R.id.col_libelle);
        TextView txtPrix = vue.findViewById(R.id.col_prix);
        RadioButton radio = vue.findViewById(R.id.radio_selection);

        if (article != null) {
            txtLibelle.setText(article.getLabel());
            double prixDouble = service.getPrixArticle(article);
            txtPrix.setText(String.format(Locale.FRANCE, getString(R.string.choix_article_prix_format), prixDouble));

            boolean estSelectionne = articleSelectionne != null && article.getId().equals(articleSelectionne.getId());
            radio.setChecked(estSelectionne);
            int couleurRadio = estSelectionne ? getResources().getColor(R.color.vert_radio) : Color.LTGRAY;
            radio.setButtonTintList(ColorStateList.valueOf(couleurRadio));
        }
        vue.setBackgroundColor(getResources().getColor(R.color.fond_ecran));
    }

    /**
     * Définit les écouteurs d'événements pour les composants.
     */
    private void configurerEcouteurs() {
        listView.setOnItemClickListener((parent, view, position, id) -> {
            articleSelectionne = adapter.getItem(position);
            cacherErreur();
            adapter.notifyDataSetChanged();

            if (articleSelectionne != null) {
                double prixDouble = service.getPrixArticle(articleSelectionne);
                inputPrixUnitaire.setText(String.format(Locale.FRANCE, getString(R.string.choix_article_prix_format), prixDouble));
                calculerTotal();
            }
        });

        inputQuantite.addTextChangedListener(creerTextWatcher());
        inputRemise.addTextChangedListener(creerRemiseWatcher());

        TextWatcher rechercheWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!isModeModificationLigne) {
                    traiterRecherche();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        inputRechercheArticle.addTextChangedListener(rechercheWatcher);
        inputRechercheId.addTextChangedListener(rechercheWatcher);
    }

    /**
     * Crée un TextWatcher pour la quantité.
     * @return Objet TextWatcher.
     */
    private TextWatcher creerTextWatcher() {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                cacherErreur();
                calculerTotal();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
    }

    /**
     * Crée un TextWatcher pour la remise avec validation.
     * @return Objet TextWatcher.
     */
    private TextWatcher creerRemiseWatcher() {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                verifierValiditeRemise(s.toString());
                cacherErreur();
                calculerTotal();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
    }

    /**
     * Vérifie si la remise est dans les limites autorisées.
     * @param val Valeur de la remise.
     */
    private void verifierValiditeRemise(String val) {
        if (!val.isEmpty()) {
            try {
                if (Integer.parseInt(val) > 100) {
                    inputRemise.setError(getString(R.string.choix_article_erreur_remise_max));
                }
            } catch (Exception e) {}
        }
    }

    /**
     * Analyse l'Intent pour activer le mode modification si nécessaire.
     * @param intent Intent de l'activité.
     */
    private void gererModeModification(Intent intent) {
        if (intent.hasExtra(getString(R.string.choix_article_extra_article_modifier))) {
            isModeModificationLigne = true;
            Article articleAModifier = (Article) intent.getSerializableExtra(getString(R.string.choix_article_extra_article_modifier));
            configurerVueModification(articleAModifier, intent.getIntExtra(getString(R.string.choix_article_extra_qte_initiale), 1),
                    intent.getIntExtra(getString(R.string.choix_article_extra_remise_initiale), 0));
        } else {
            service.trierArticles(getString(R.string.choix_article_colonne_libelle), true);
            mettreAJourIconesTri();
            miseAJourPagination();
        }
    }

    /**
     * Prépare les champs pour la modification d'un article existant.
     * @param article L'article.
     * @param qte Sa quantité.
     * @param remise Sa remise.
     */
    private void configurerVueModification(Article article, int qte, int remise) {
        btnAjouter.setText(R.string.commande_choix_article_btn_modifier);
        articleSelectionne = article;
        inputQuantite.setText(String.valueOf(qte));
        inputRemise.setText(String.valueOf(remise));
        double prixDouble = service.getPrixArticle(article);
        inputPrixUnitaire.setText(String.format(Locale.FRANCE, getString(R.string.choix_article_prix_format), prixDouble));
        calculerTotal();

        articlesAffiches.clear();
        articlesAffiches.add(article);
        adapter.notifyDataSetChanged();

        txtPagination.setVisibility(View.GONE);
        btnPrecedent.setVisibility(View.GONE);
        btnSuivant.setVisibility(View.GONE);
        inputRechercheArticle.setEnabled(false);
        inputRechercheId.setEnabled(false);
    }

    /**
     * Affiche un bandeau d'erreur rouge.
     * @param message Message d'erreur.
     */
    private void afficherErreurGlobal(String message) {
        bandeauErreur.setBackgroundResource(R.drawable.bg_bandeau_erreur);
        bandeauErreur.setText(message);
        txtTitrePage.setVisibility(View.GONE);
        bandeauErreur.setVisibility(View.VISIBLE);
    }

    /**
     * Cache le bandeau d'erreur.
     */
    private void cacherErreur() {
        if (bandeauErreur.getVisibility() == View.VISIBLE) {
            bandeauErreur.setVisibility(View.GONE);
            txtTitrePage.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Action de tri par libellé.
     * @param v Vue cliquée.
     */
    public void trierParLibelle(View v) {
        if (!isModeModificationLigne) {
            appliquerTri(getString(R.string.choix_article_colonne_libelle));
        }
    }

    /**
     * Action de tri par prix.
     * @param v Vue cliquée.
     */
    public void trierParPrix(View v) {
        if (!isModeModificationLigne) {
            appliquerTri(getString(R.string.choix_article_colonne_prix));
        }
    }

    /**
     * Logique centrale pour appliquer un tri.
     * @param nouvelleColonne Colonne cible.
     */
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

    /**
     * Met à jour les flèches de tri sur les en-têtes.
     */
    private void mettreAJourIconesTri() {
        headerLibelle.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerPrix.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        int icone = triAscendant ? R.drawable.ic_fleche_haut : R.drawable.ic_fleche_bas;
        if (getString(R.string.choix_article_colonne_libelle).equals(colonneTriActuelle)) {
            headerLibelle.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        } else if (getString(R.string.choix_article_colonne_prix).equals(colonneTriActuelle)) {
            headerPrix.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        }
    }

    /**
     * Exécute le filtrage et rafraîchit la pagination.
     */
    private void traiterRecherche() {
        String libelle = inputRechercheArticle.getText() != null ? inputRechercheArticle.getText().toString() : "";
        String id = inputRechercheId.getText() != null ? inputRechercheId.getText().toString() : "";

        service.filtrerArticles(libelle, id);
        service.trierArticles(colonneTriActuelle, triAscendant);

        articleSelectionne = null;
        inputPrixUnitaire.setText("");
        inputPrixTotal.setText("");
        pageActuelle = 0;
        miseAJourMessageVide();
        miseAJourPagination();
    }

    /**
     * Définit le texte du message quand la liste est vide.
     */
    private void miseAJourMessageVide() {
        int resId = service.estBaseArticlesVide() ? R.string.liste_vide_article_base_vide : R.string.liste_vide_article_recherche;
        emptyViewArticles.setText(resId);
    }

    /**
     * Action de réinitialisation des filtres.
     * @param v Vue cliquée.
     */
    public void effacerFiltres(View v) {
        if (!isModeModificationLigne) {
            inputRechercheArticle.setText("");
            inputRechercheId.setText("");
        }
    }

    /**
     * Met à jour la liste des articles et les boutons pour la pagination.
     */
    private void miseAJourPagination() {
        List<Article> nouvellePage = service.getArticlesPourPage(pageActuelle);
        articlesAffiches.clear();
        articlesAffiches.addAll(nouvellePage);
        adapter.notifyDataSetChanged();

        int totalPages = service.getNombreTotalPages();
        txtPagination.setText(String.format(getString(R.string.choix_article_pagination), (pageActuelle + 1), totalPages));

        configurerBoutonPagination(btnPrecedent, pageActuelle > 0);
        configurerBoutonPagination(btnSuivant, (pageActuelle + 1) < totalPages);
    }

    /**
     * Grise ou active un bouton de pagination.
     * @param btn Bouton à modifier.
     * @param actif État souhaité.
     */
    private void configurerBoutonPagination(Button btn, boolean actif) {
        btn.setEnabled(actif);
        btn.setAlpha(actif ? 1.0f : 0.5f);
    }

    /**
     * Action pour reculer d'une page.
     * @param v Vue cliquée.
     */
    public void pagePrecedente(View v) {
        if (pageActuelle > 0) {
            pageActuelle--;
            miseAJourPagination();
        }
    }

    /**
     * Action pour avancer d'une page.
     * @param v Vue cliquée.
     */
    public void pageSuivante(View v) {
        if (pageActuelle < service.getNombreTotalPages() - 1) {
            pageActuelle++;
            miseAJourPagination();
        }
    }

    /**
     * Recalcule et affiche le montant total de la ligne.
     */
    private void calculerTotal() {
        String totalTxt = "0.00 €";
        if (articleSelectionne != null) {
            try {
                double total = service.calculerTotal(articleSelectionne, inputQuantite.getText().toString(), inputRemise.getText().toString());
                totalTxt = String.format(Locale.FRANCE, getString(R.string.choix_article_total_format), total);
            } catch (Exception e) {}
        }
        inputPrixTotal.setText(totalTxt);
    }

    /**
     * Action finale pour ajouter l'article au panier.
     * @param v Vue cliquée.
     */
    public void ajouterArticleAuPanier(View v) {
        if (validerSaisie()) {
            lancerResumeCommande();
        }
    }

    /**
     * Vérifie la validité des champs saisis.
     * @return True si les données sont valides.
     */
    private boolean validerSaisie() {
        boolean valide = true;
        if (articleSelectionne == null) {
            Toast.makeText(this, getString(R.string.choix_article_erreur_select_article), Toast.LENGTH_SHORT).show();
            valide = false;
        } else {
            String qteStr = inputQuantite.getText().toString();
            if (qteStr.isEmpty()) {
                afficherErreurGlobal(getString(R.string.erreur_quantite_vide));
                valide = false;
            } else if (Integer.parseInt(qteStr) <= 0) {
                afficherErreurGlobal(getString(R.string.erreur_quantite_nulle));
                valide = false;
            }
        }
        return valide;
    }

    /**
     * Prépare et démarre l'activité du résumé de commande.
     */
    private void lancerResumeCommande() {
        int qte = Integer.parseInt(inputQuantite.getText().toString());
        String remiseStr = inputRemise.getText().toString();
        int remise = remiseStr.isEmpty() ? 0 : Integer.parseInt(remiseStr);

        Intent intent = new Intent(this, ResumeCommandeActivite.class);
        remplirIntentResume(intent, qte, remise);
        startActivity(intent);
    }

    /**
     * Remplit l'intent avec les données nécessaires au résumé.
     * @param intent Intent cible.
     * @param qte Quantité.
     * @param remise Remise.
     */
    private void remplirIntentResume(Intent intent, int qte, int remise) {
        intent.putExtra(ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE, clientCommande);
        intent.putExtra(ResumeCommandeActivite.EXTRA_ARTICLE_AJOUTE, articleSelectionne);
        intent.putExtra(ResumeCommandeActivite.EXTRA_QUANTITE_AJOUTEE, qte);
        intent.putExtra(ResumeCommandeActivite.EXTRA_REMISE_AJOUTEE, remise);
        intent.putExtra(ResumeCommandeActivite.EXTRA_TMS_SAISIE, DateUtilitaire.getMaintenantDate());

        if (getIntent().hasExtra(getString(R.string.choix_article_extra_est_modification))) {
            intent.putExtra(getString(R.string.choix_article_extra_retour_modification), true);
        }
        if (commandeEnCoursEdition != null) {
            intent.putExtra(getString(R.string.choix_article_extra_commande_source), commandeEnCoursEdition);
            intent.putExtra(getString(R.string.choix_article_extra_edition_commande), true);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        }
    }

    /**
     * Action pour revenir en arrière.
     * @param v Vue cliquée.
     */
    public void retourEtapePrecedente(View v) {
        finish();
    }
}
