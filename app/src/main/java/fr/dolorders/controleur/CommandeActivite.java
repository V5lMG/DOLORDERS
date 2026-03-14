/*
 * Pas de copyright ni de droit d'auteur           28/01/2026
 * CommandeActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.service.CommandeService;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Activite affichant les commandes locales (non synchronisees).
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeActivite extends BaseActivite {

    /** Widget liste pour afficher les commandes enregistrees. */
    private ListView listView;

    /** Widget texte affiche uniquement quand il n'y a pas de commandes. */
    private TextView txtListeVide;

    /** Conteneur de l'en-tete du tableau de commandes. */
    private View layoutHeader;

    /** Champ de saisie pour filtrer les commandes par nom de client. */
    private EditText inputRecherche;

    /** Adaptateur pour lier les objets Commande a la ListView. */
    private ArrayAdapter<Commande> adapter;

    /** Liste des commandes filtrees actuellement visibles a l'ecran. */
    private List<Commande> listeCommandesAffichees;

    /** Liste contenant la totalite des commandes locales chargees. */
    private List<Commande> listeCommandesComplete;

    /** Service gerant les operations sur les commandes. */
    private CommandeService service;

    /**
     * Fournit l'identifiant du layout de l'ecran courant.
     *
     * @return L'identifiant de la ressource layout
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.donnee_stockee_commande;
    }

    /**
     * Initialise l'activite et charge les commandes.
     *
     * @param savedInstanceState Etat sauvegarde de l'instance
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        configurerEntete(
                R.string.menu_commandes,
                R.drawable.ic_commande,
                true
        );

        service = new CommandeService(this);
        listeCommandesAffichees = new ArrayList<>();
        listeCommandesComplete = new ArrayList<>();

        initialiserVues();
        configurerAdapter();
        configurerFiltrage();
    }

    /**
     * Rafraichit les donnees a chaque fois que l'on revient sur cette page.
     */
    @Override
    protected void onResume() {
        super.onResume();
        rafraichirDonnees();
    }

    /**
     * Relie les attributs Java aux composants graphiques du XML.
     */
    private void initialiserVues() {
        listView = findViewById(R.id.listview_commandes);
        txtListeVide = findViewById(R.id.txt_liste_vide);
        layoutHeader = findViewById(R.id.layout_header_tableau);
        inputRecherche = findViewById(R.id.edit_recherche_client);
    }

    /**
     * Configure l'adaptateur pour afficher les lignes du tableau.
     */
    private void configurerAdapter() {
        adapter = new ArrayAdapter<Commande>(
                this,
                R.layout.item_commande_ligne,
                listeCommandesAffichees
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
                            R.layout.item_commande_ligne,
                            parent,
                            false
                    );
                }
                remplirLigneCommande(vue, getItem(pos));
                return vue;
            }
        };
        listView.setAdapter(adapter);
    }

    /**
     * Remplit les composants d'une ligne du tableau avec les infos.
     *
     * @param view Vue de la ligne
     * @param cmd Objet commande a afficher
     */
    private void remplirLigneCommande(View view, Commande cmd) {
        if (cmd != null) {
            TextView txtClient = view.findViewById(R.id.txt_client);
            TextView txtQte = view.findViewById(R.id.txt_quantite);
            TextView txtTotal = view.findViewById(R.id.txt_total);
            TextView txtDate = view.findViewById(R.id.txt_date);
            ImageButton btnVisu = view.findViewById(R.id.btn_visualiser);
            ImageButton btnSuppr = view.findViewById(R.id.btn_supprimer);

            txtClient.setText(cmd.getNomClient());

            String qte = String.valueOf(service.calculerQuantiteTotale(cmd));
            txtQte.setText(qte);

            String devise = getString(R.string.generique_devise_euro);
            String totalStr = String.format(
                    Locale.FRANCE, devise, cmd.getTotalTTC()
            );
            txtTotal.setText(totalStr);

            String dateFormatee = DateUtilitaire
                    .formaterDatePourAffichageDateSeule(cmd.getDateCommande());
            txtDate.setText(dateFormatee);

            btnVisu.setOnClickListener(v -> onClickVisualiser(cmd));
            btnSuppr.setOnClickListener(v -> onClickSupprimer(cmd));
        }
    }

    /**
     * Ajoute un ecouteur sur le champ de recherche pour filtrer en temps reel.
     */
    private void configurerFiltrage() {
        inputRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                appliquerFiltre(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        inputRecherche.setOnEditorActionListener((v, actionId, event) -> {
            boolean isHandled = false;
            boolean isDone = (actionId == EditorInfo.IME_ACTION_DONE);
            boolean isUnspec = (actionId == EditorInfo.IME_ACTION_UNSPECIFIED);

            if (isDone || isUnspec) {
                masquerClavier();
                v.clearFocus();
                isHandled = true;
            }
            return isHandled;
        });
    }

    /**
     * Charge les commandes depuis le stockage et applique le filtre actuel.
     */
    private void rafraichirDonnees() {
        listeCommandesComplete = service.recupererToutesLesCommandesLocales();
        appliquerFiltre(inputRecherche.getText().toString());
    }

    /**
     * Filtre la liste des commandes selon le texte saisi.
     *
     * @param filtre Texte de recherche
     */
    private void appliquerFiltre(String filtre) {
        listeCommandesAffichees.clear();
        List<Commande> filtrees = service.filtrerCommandesParClient(
                listeCommandesComplete,
                filtre
        );
        listeCommandesAffichees.addAll(filtrees);

        adapter.notifyDataSetChanged();
        actualiserInterface();
    }

    /**
     * Gere l'affichage des composants si la liste est vide ou non.
     */
    private void actualiserInterface() {
        boolean listeEstVide = listeCommandesAffichees.isEmpty();
        int visibiliteListe = listeEstVide ? View.GONE : View.VISIBLE;
        int visibiliteMessage = listeEstVide ? View.VISIBLE : View.GONE;

        listView.setVisibility(visibiliteListe);
        layoutHeader.setVisibility(visibiliteListe);
        txtListeVide.setVisibility(visibiliteMessage);
    }

    /**
     * Action declenchee par le bouton d'ajout pour creer une commande.
     *
     * @param v Vue du bouton clique
     */
    public void onClickCreerCommande(View v) {
        startActivity(new Intent(this, RechercheClientActivite.class));
    }

    /**
     * Action pour ouvrir le resume d'une commande en mode visualisation.
     *
     * @param cmd Commande choisie
     */
    private void onClickVisualiser(Commande cmd) {
        Intent intent = new Intent(this, ResumeCommandeActivite.class);
        String extraCmd = ResumeCommandeActivite.EXTRA_COMMANDE_EXISTANTE;
        String extraMode = ResumeCommandeActivite.EXTRA_MODE_VISUALISATION;

        intent.putExtra(extraCmd, cmd);
        intent.putExtra(extraMode, true);
        startActivity(intent);
    }

    /**
     * Demande confirmation a l'utilisateur avant de supprimer une commande.
     *
     * @param cmd Commande a supprimer
     */
    private void onClickSupprimer(Commande cmd) {
        String titre = getString(R.string.commande_dialog_supprimer_titre);
        String msg = getString(
                R.string.commande_dialog_supprimer_message,
                cmd.getNomClient()
        );
        String btnSuppr = getString(R.string.btn_supprimer);
        String btnAnnuler = getString(R.string.btn_annuler);

        new AlertDialog.Builder(this)
                .setTitle(titre)
                .setMessage(msg)
                .setPositiveButton(btnSuppr, (dialog, which) ->
                        executerSuppression(cmd))
                .setNegativeButton(btnAnnuler, null)
                .show();
    }

    /**
     * Lance la suppression effective de la commande via le service.
     *
     * @param cmd Commande a effacer
     */
    private void executerSuppression(Commande cmd) {
        if (service.supprimerCommande(cmd)) {
            traiterSuccesSuppression(cmd);
        } else {
            String msgErr = getString(R.string.commande_liste_err_suppr);
            Toast.makeText(this, msgErr, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Met a jour les listes et l'affichage apres une suppression reussie.
     *
     * @param cmd Commande supprimee
     */
    private void traiterSuccesSuppression(Commande cmd) {
        listeCommandesComplete.remove(cmd);
        adapter.remove(cmd);
        adapter.notifyDataSetChanged();
        actualiserInterface();

        String msgToast = getString(R.string.commande_liste_toast_suppr);
        Toast.makeText(this, msgToast, Toast.LENGTH_SHORT).show();
    }
}