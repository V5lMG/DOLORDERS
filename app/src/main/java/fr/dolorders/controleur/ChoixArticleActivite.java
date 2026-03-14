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
import androidx.core.content.ContextCompat;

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
 * Activite permettant de selectionner un article a ajouter dans la commande.
 * Gere la pagination et le calcul du prix total selon quantite et remise.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ChoixArticleActivite extends BaseActivite {

    /** Client selectionne pour la commande en cours. */
    private Client clientCommande;

    /** Widget liste affichant les articles disponibles. */
    private ListView listView;

    /** Adaptateur pour la gestion des articles dans la liste. */
    private ArrayAdapter<Article> adapter;

    /** Article actuellement selectionne par l'utilisateur. */
    private Article articleSelectionne;

    /** Service gerant la logique metier liee aux articles. */
    private ChoixArticleService service;

    /** Widget texte affichant le titre de la page. */
    private TextView txtTitrePage;

    /** Widget texte affichant le titre dans la zone d'entete. */
    private TextView txtTitreEntete;

    /** Widget texte affichant les messages d'erreur critiques. */
    private TextView bandeauErreur;

    /** Identifiant de la colonne sur laquelle porte le tri actuel. */
    private String colonneTriActuelle = "LIBELLE";

    /** Sens du tri actuel. */
    private boolean triAscendant = true;

    /** En-tete cliquable pour le tri par libelle. */
    private TextView headerLibelle;

    /** En-tete cliquable pour le tri par prix. */
    private TextView headerPrix;

    /** Liste des articles affiches dans la page courante. */
    private final List<Article> articlesAffiches = new ArrayList<>();

    /** Numero de la page actuellement consultee. */
    private int pageActuelle = 0;

    /** Widget texte affichant les informations de pagination. */
    private TextView txtPagination;

    /** Bouton de navigation vers la page precedente. */
    private Button btnPrecedent;

    /** Bouton de navigation vers la page suivante. */
    private Button btnSuivant;

    /** Champ de saisie pour la quantite souhaitee. */
    private EditText inputQuantite;

    /** Champ de saisie pour le pourcentage de remise. */
    private EditText inputRemise;

    /** Champ d'affichage du prix unitaire de l'article. */
    private EditText inputPrixUnitaire;

    /** Champ d'affichage du prix total de la ligne. */
    private EditText inputPrixTotal;

    /** Champ de saisie pour le filtrage par libelle. */
    private TextInputEditText inputRechercheArticle;

    /** Champ de saisie pour le filtrage par ID. */
    private TextInputEditText inputRechercheId;

    /** Bouton d'action pour valider l'ajout au panier. */
    private MaterialButton btnAjouter;

    /** Widget affiche lorsque la recherche ne donne aucun resultat. */
    private TextView emptyViewArticles;

    /** Objet commande si modification d'une commande existante. */
    private Commande commandeEnCoursEdition = null;

    /** Indicateur du mode modification d'une ligne de commande. */
    private boolean isModeModificationLigne = false;

    /**
     * Fournit l'identifiant du layout de l'ecran courant.
     *
     * @return L'identifiant de la ressource layout
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_article;
    }

    /**
     * Initialise l'activite et recupere les parametres d'intention.
     *
     * @param savedInstanceState Etat sauvegarde de l'instance
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(
                R.string.commande_choix_article_titre,
                R.drawable.ic_caddie,
                true
        );

        service = new ChoixArticleService(this);
        articleSelectionne = null;

        Intent intent = getIntent();
        String extraClient = getString(R.string.choix_article_extra_client);

        if (intent != null && intent.hasExtra(extraClient)) {
            clientCommande = (Client) intent.getSerializableExtra(extraClient);
        }

        initialiserVues();
        configurerAdapter();
        configurerEcouteurs();
        gererModeModification(intent);

        String extraSource = getString(
                R.string.choix_article_extra_commande_source
        );
        if (intent != null && intent.hasExtra(extraSource)) {
            commandeEnCoursEdition = (Commande) intent
                    .getSerializableExtra(extraSource);
        }
    }

    /**
     * Initialise les composants graphiques et les libelles.
     */
    private void initialiserVues() {
        txtTitreEntete = findViewById(R.id.page_titre);
        if (txtTitreEntete != null && clientCommande != null) {
            String titre = getString(
                    R.string.commande_choix_article_titre,
                    clientCommande.getNom()
            );
            txtTitreEntete.setText(titre);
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
     * Configure l'adaptateur de la liste d'articles.
     */
    private void configurerAdapter() {
        adapter = new ArrayAdapter<>(
                this,
                R.layout.item_article_recherche,
                articlesAffiches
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
                            R.layout.item_article_recherche,
                            parent,
                            false
                    );
                }
                mettreAJourItemVue(vue, getItem(pos));
                return vue;
            }
        };
        miseAJourMessageVide();
        listView.setAdapter(adapter);
    }

    /**
     * Met a jour graphiquement une ligne de la liste d'articles.
     *
     * @param vue Vue de la ligne
     * @param article Objet article concerne
     */
    private void mettreAJourItemVue(View vue, Article article) {
        TextView txtLibelle = vue.findViewById(R.id.col_libelle);
        TextView txtPrix = vue.findViewById(R.id.col_prix);
        RadioButton radio = vue.findViewById(R.id.radio_selection);

        if (article != null) {
            txtLibelle.setText(article.getLabel());
            double prixDouble = service.getPrixArticle(article);
            String formatPrix = getString(R.string.choix_article_prix_format);
            txtPrix.setText(String.format(Locale.FRANCE, formatPrix, prixDouble));

            boolean estSelectionne = articleSelectionne != null
                    && article.getId().equals(articleSelectionne.getId());

            radio.setChecked(estSelectionne);
            int vertRadio = ContextCompat.getColor(this, R.color.vert_radio);
            int coulRadio = estSelectionne ? vertRadio : Color.LTGRAY;
            radio.setButtonTintList(ColorStateList.valueOf(coulRadio));
        }
        vue.setBackgroundColor(ContextCompat.getColor(this, R.color.fond_ecran));
    }

    /**
     * Definit les ecouteurs d'evenements pour les composants interactifs.
     */
    private void configurerEcouteurs() {
        listView.setOnItemClickListener((parent, view, position, id) -> {
            articleSelectionne = adapter.getItem(position);
            cacherErreur();
            adapter.notifyDataSetChanged();

            if (articleSelectionne != null) {
                double prix = service.getPrixArticle(articleSelectionne);
                String format = getString(R.string.choix_article_prix_format);
                inputPrixUnitaire.setText(
                        String.format(Locale.FRANCE, format, prix)
                );
                calculerTotal();
            }
        });

        inputQuantite.addTextChangedListener(creerTextWatcher());
        inputRemise.addTextChangedListener(creerRemiseWatcher());

        TextWatcher rechercheWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start,
                                          int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start,
                                      int before, int count) {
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
     * Cree un ecouteur de texte pour la quantite.
     *
     * @return L'ecouteur instancie
     */
    private TextWatcher creerTextWatcher() {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start,
                                          int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start,
                                      int before, int count) {
                cacherErreur();
                calculerTotal();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        };
    }

    /**
     * Cree un ecouteur de texte pour la remise avec validation.
     *
     * @return L'ecouteur instancie
     */
    private TextWatcher creerRemiseWatcher() {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start,
                                          int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start,
                                      int before, int count) {
                verifierValiditeRemise(s.toString());
                cacherErreur();
                calculerTotal();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        };
    }

    /**
     * Verifie si la remise est dans les limites autorisees.
     *
     * @param val Valeur saisie de la remise
     */
    private void verifierValiditeRemise(String val) {
        if (!val.isEmpty()) {
            try {
                if (Integer.parseInt(val) > 100) {
                    String msg = getString(
                            R.string.choix_article_erreur_remise_max
                    );
                    inputRemise.setError(msg);
                }
            } catch (NumberFormatException e) {
                // Ignore silencieusement les erreurs de parsing
            }
        }
    }

    /**
     * Analyse l'intention pour activer le mode modification si necessaire.
     *
     * @param intent L'intention ayant lance l'activite
     */
    private void gererModeModification(Intent intent) {
        String extraModif = getString(
                R.string.choix_article_extra_article_modifier
        );
        String extraQte = getString(R.string.choix_article_extra_qte_initiale);
        String extraRemise = getString(
                R.string.choix_article_extra_remise_initiale
        );

        if (intent != null && intent.hasExtra(extraModif)) {
            isModeModificationLigne = true;
            Article article = (Article) intent.getSerializableExtra(extraModif);
            int qte = intent.getIntExtra(extraQte, 1);
            int remise = intent.getIntExtra(extraRemise, 0);

            configurerVueModification(article, qte, remise);
        } else {
            String colTri = getString(R.string.choix_article_colonne_libelle);
            service.trierArticles(colTri, true);
            mettreAJourIconesTri();
            miseAJourPagination();
        }
    }

    /**
     * Prepare les champs pour la modification d'un article existant.
     *
     * @param article L'article a modifier
     * @param qte Sa quantite actuelle
     * @param remise Sa remise actuelle
     */
    private void configurerVueModification(Article article, int qte, int remise) {
        btnAjouter.setText(R.string.commande_choix_article_btn_modifier);
        articleSelectionne = article;
        inputQuantite.setText(String.valueOf(qte));
        inputRemise.setText(String.valueOf(remise));

        double prix = service.getPrixArticle(article);
        String format = getString(R.string.choix_article_prix_format);
        inputPrixUnitaire.setText(String.format(Locale.FRANCE, format, prix));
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
     *
     * @param message Message d'erreur a presenter
     */
    private void afficherErreurGlobal(String message) {
        bandeauErreur.setBackgroundResource(R.drawable.bg_bandeau_erreur);
        bandeauErreur.setText(message);
        txtTitrePage.setVisibility(View.GONE);
        bandeauErreur.setVisibility(View.VISIBLE);
    }

    /**
     * Cache le bandeau d'erreur s'il est visible.
     */
    private void cacherErreur() {
        if (bandeauErreur.getVisibility() == View.VISIBLE) {
            bandeauErreur.setVisibility(View.GONE);
            txtTitrePage.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Declenche le tri de la liste par libelle.
     *
     * @param v La vue cliquee
     */
    public void trierParLibelle(View v) {
        if (!isModeModificationLigne) {
            appliquerTri(getString(R.string.choix_article_colonne_libelle));
        }
    }

    /**
     * Declenche le tri de la liste par prix.
     *
     * @param v La vue cliquee
     */
    public void trierParPrix(View v) {
        if (!isModeModificationLigne) {
            appliquerTri(getString(R.string.choix_article_colonne_prix));
        }
    }

    /**
     * Logique centrale pour appliquer un tri de liste.
     *
     * @param nouvelleColonne La colonne cible pour le tri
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
     * Met a jour les fleches de tri sur les en-tetes.
     */
    private void mettreAJourIconesTri() {
        headerLibelle.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerPrix.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);

        int icone = triAscendant
                ? R.drawable.ic_fleche_haut
                : R.drawable.ic_fleche_bas;
        String colLib = getString(R.string.choix_article_colonne_libelle);
        String colPrix = getString(R.string.choix_article_colonne_prix);

        if (colLib.equals(colonneTriActuelle)) {
            headerLibelle.setCompoundDrawablesWithIntrinsicBounds(
                    0, 0, icone, 0
            );
        } else if (colPrix.equals(colonneTriActuelle)) {
            headerPrix.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        }
    }

    /**
     * Execute le filtrage et rafraichit la pagination.
     */
    private void traiterRecherche() {
        Editable textLib = inputRechercheArticle.getText();
        Editable textId = inputRechercheId.getText();

        String libelle = textLib != null ? textLib.toString() : "";
        String id = textId != null ? textId.toString() : "";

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
     * Definit le texte a afficher quand la liste est vide.
     */
    private void miseAJourMessageVide() {
        int resId = service.estBaseArticlesVide()
                ? R.string.liste_vide_article_base_vide
                : R.string.liste_vide_article_recherche;
        emptyViewArticles.setText(resId);
    }

    /**
     * Efface les champs de filtrage.
     *
     * @param v La vue cliquee
     */
    public void effacerFiltres(View v) {
        if (!isModeModificationLigne) {
            inputRechercheArticle.setText("");
            inputRechercheId.setText("");
        }
    }

    /**
     * Met a jour la liste des articles et les boutons de pagination.
     */
    private void miseAJourPagination() {
        List<Article> nouvellePage = service.getArticlesPourPage(pageActuelle);
        articlesAffiches.clear();
        articlesAffiches.addAll(nouvellePage);
        adapter.notifyDataSetChanged();

        int totalPages = service.getNombreTotalPages();
        String formatPage = getString(R.string.choix_article_pagination);
        txtPagination.setText(
                String.format(formatPage, (pageActuelle + 1), totalPages)
        );

        configurerBoutonPagination(btnPrecedent, pageActuelle > 0);
        configurerBoutonPagination(btnSuivant, (pageActuelle + 1) < totalPages);
    }

    /**
     * Grise ou active un bouton lie a la pagination.
     *
     * @param btn Bouton a modifier
     * @param actif Etat d'activation souhaite
     */
    private void configurerBoutonPagination(Button btn, boolean actif) {
        btn.setEnabled(actif);
        btn.setAlpha(actif ? 1.0f : 0.5f);
    }

    /**
     * Fait reculer la liste d'une page.
     *
     * @param v La vue cliquee
     */
    public void pagePrecedente(View v) {
        if (pageActuelle > 0) {
            pageActuelle--;
            miseAJourPagination();
        }
    }

    /**
     * Fait avancer la liste d'une page.
     *
     * @param v La vue cliquee
     */
    public void pageSuivante(View v) {
        if (pageActuelle < service.getNombreTotalPages() - 1) {
            pageActuelle++;
            miseAJourPagination();
        }
    }

    /**
     * Recalcule et affiche le montant total de la ligne courante.
     */
    private void calculerTotal() {
        String totalTxt = "0.00 €";
        if (articleSelectionne != null) {
            try {
                String qte = inputQuantite.getText().toString();
                String remise = inputRemise.getText().toString();
                double total = service.calculerTotal(
                        articleSelectionne, qte, remise
                );
                String format = getString(R.string.choix_article_total_format);
                totalTxt = String.format(Locale.FRANCE, format, total);
            } catch (Exception e) {
                // Valeur par defaut maintenue en cas d'erreur de calcul
            }
        }
        inputPrixTotal.setText(totalTxt);
    }

    /**
     * Verifie la saisie et lance l'ajout si valide.
     *
     * @param v La vue cliquee
     */
    public void ajouterArticleAuPanier(View v) {
        if (validerSaisie()) {
            lancerResumeCommande();
        }
    }

    /**
     * Verifie si les donnees saisies sont correctes.
     *
     * @return Vrai si tout est conforme
     */
    private boolean validerSaisie() {
        boolean valide = true;
        if (articleSelectionne == null) {
            String msg = getString(R.string.choix_article_erreur_select_article);
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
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
     * Prepare et demarre l'activite contenant le resume de la commande.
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
     * Ajoute les donnees de l'article a l'intention de resume.
     *
     * @param intent Intention cible a remplir
     * @param qte Quantite d'articles
     * @param remise Remise applicable
     */
    private void remplirIntentResume(Intent intent, int qte, int remise) {
        intent.putExtra(
                ChoixClientActivite.EXTRA_CLIENT_SELECTIONNE,
                clientCommande
        );
        intent.putExtra(
                ResumeCommandeActivite.EXTRA_ARTICLE_AJOUTE,
                articleSelectionne
        );
        intent.putExtra(ResumeCommandeActivite.EXTRA_QUANTITE_AJOUTEE, qte);
        intent.putExtra(ResumeCommandeActivite.EXTRA_REMISE_AJOUTEE, remise);
        intent.putExtra(
                ResumeCommandeActivite.EXTRA_TMS_SAISIE,
                DateUtilitaire.getMaintenantDate()
        );

        String extraEstModif = getString(
                R.string.choix_article_extra_est_modification
        );
        String extraRetModif = getString(
                R.string.choix_article_extra_retour_modification
        );

        if (getIntent().hasExtra(extraEstModif)) {
            intent.putExtra(extraRetModif, true);
        }

        if (commandeEnCoursEdition != null) {
            String extraSrc = getString(
                    R.string.choix_article_extra_commande_source
            );
            String extraEd = getString(
                    R.string.choix_article_extra_edition_commande
            );

            intent.putExtra(extraSrc, commandeEnCoursEdition);
            intent.putExtra(extraEd, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        }
    }

    /**
     * Ferme l'ecran courant pour revenir au precedent.
     *
     * @param v La vue cliquee
     */
    public void retourEtapePrecedente(View v) {
        finish();
    }
}