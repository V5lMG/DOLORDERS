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
 * Activité affichant les commandes locales (non synchronisées).
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeActivite extends BaseActivite {

    /** Widget liste pour afficher les commandes enregistrées */
    private ListView listView;

    /** Widget texte affiché uniquement quand il n'y a pas de commandes */
    private TextView txtListeVide;

    /** Conteneur de l'en-tête du tableau de commandes */
    private View layoutHeader;

    /** Champ de saisie pour filtrer les commandes par nom de client */
    private EditText inputRecherche;

    /** Adaptateur pour lier les objets Commande à la ListView */
    private ArrayAdapter<Commande> adapter;

    /** Liste des commandes filtrées actuellement visibles à l'écran */
    private List<Commande> listeCommandesAffichees;

    /** Liste contenant la totalité des commandes locales chargées */
    private List<Commande> listeCommandesComplete;

    /** Service gérant les opérations sur les commandes */
    private CommandeService service;

    @Override
    protected int getLayoutContenu() {
        return R.layout.donnee_stockee_commande;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuration de l'entête : Titre "Commandes non synchronisées", icône commande, header bas visible
        configurerEntete(R.string.menu_commandes, R.drawable.ic_commande, true);

        service = new CommandeService(this);
        listeCommandesAffichees = new ArrayList<>();
        listeCommandesComplete = new ArrayList<>();

        initialiserVues();
        configurerAdapter();
        configurerFiltrage();
    }

    /**
     * Rafraîchit les données à chaque fois que l'on revient sur cette page.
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
        adapter = new ArrayAdapter<Commande>(this, R.layout.item_commande_ligne, listeCommandesAffichees) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View vue = convertView != null ? convertView : getLayoutInflater().inflate(R.layout.item_commande_ligne, parent, false);
                remplirLigneCommande(vue, getItem(position));
                return vue;
            }
        };
        listView.setAdapter(adapter);
    }

    /**
     * Remplit les composants d'une ligne du tableau avec les infos d'une commande.
     * @param view Vue de la ligne.
     * @param cmd Objet commande à afficher.
     */
    private void remplirLigneCommande(View view, Commande cmd) {
        if (cmd != null) {
            TextView txtClient = view.findViewById(R.id.txt_client);
            TextView txtQte = view.findViewById(R.id.txt_quantite);
            TextView txtTotal = view.findViewById(R.id.txt_total);
            TextView txtDate = view.findViewById(R.id.txt_date);
            ImageButton btnVisualiser = view.findViewById(R.id.btn_visualiser);
            ImageButton btnSupprimer = view.findViewById(R.id.btn_supprimer);

            txtClient.setText(cmd.getNomClient());
            txtQte.setText(String.valueOf(service.calculerQuantiteTotale(cmd)));
            txtTotal.setText(String.format(Locale.FRANCE, getString(R.string.generique_devise_euro), cmd.getTotalTTC()));
            txtDate.setText(DateUtilitaire.formaterDatePourAffichageDateSeule(cmd.getDateCommande()));

            btnVisualiser.setOnClickListener(v -> onClickVisualiser(cmd));
            btnSupprimer.setOnClickListener(v -> onClickSupprimer(cmd));
        }
    }

    /**
     * Ajoute un écouteur sur le champ de recherche pour filtrer en temps réel.
     */
    private void configurerFiltrage() {
        inputRecherche.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                appliquerFiltre(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Gestion explicite de la validation pour fermer le clavier et enlever le focus
        inputRecherche.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_UNSPECIFIED) {
                masquerClavier();
                v.clearFocus();
                return true;
            }
            return false;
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
     * @param filtre Texte de recherche.
     */
    private void appliquerFiltre(String filtre) {
        listeCommandesAffichees.clear();
        listeCommandesAffichees.addAll(service.filtrerCommandesParClient(listeCommandesComplete, filtre));
        adapter.notifyDataSetChanged();
        actualiserInterface();
    }

    /**
     * Gère l'affichage des composants si la liste est vide ou non.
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
     * Action déclenchée par le bouton d'ajout pour créer une nouvelle commande.
     * @param v Vue du bouton cliqué.
     */
    public void onClickCreerCommande(View v) {
        startActivity(new Intent(this, RechercheClientActivite.class));
    }

    /**
     * Action pour ouvrir le résumé d'une commande en mode visualisation.
     * @param cmd Commande choisie.
     */
    private void onClickVisualiser(Commande cmd) {
        Intent intent = new Intent(this, ResumeCommandeActivite.class);
        intent.putExtra(ResumeCommandeActivite.EXTRA_COMMANDE_EXISTANTE, cmd);
        intent.putExtra(ResumeCommandeActivite.EXTRA_MODE_VISUALISATION, true);
        startActivity(intent);
    }

    /**
     * Demande confirmation à l'utilisateur avant de supprimer une commande.
     * @param cmd Commande à supprimer.
     */
    private void onClickSupprimer(Commande cmd) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.commande_dialog_supprimer_titre))
                .setMessage(getString(R.string.commande_dialog_supprimer_message, cmd.getNomClient()))
                .setPositiveButton(getString(R.string.btn_supprimer), (dialog, which) -> executerSuppression(cmd))
                .setNegativeButton(getString(R.string.btn_annuler), null)
                .show();
    }

    /**
     * Lance la suppression effective de la commande via le service.
     * @param cmd Commande à effacer.
     */
    private void executerSuppression(Commande cmd) {
        if (service.supprimerCommande(cmd)) {
            traiterSuccesSuppression(cmd);
        } else {
            Toast.makeText(this, getString(R.string.commande_liste_err_suppr), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Met à jour les listes et l'affichage après une suppression réussie.
     * @param cmd Commande supprimée.
     */
    private void traiterSuccesSuppression(Commande cmd) {
        listeCommandesComplete.remove(cmd);
        adapter.remove(cmd);
        adapter.notifyDataSetChanged();
        actualiserInterface();
        Toast.makeText(this, getString(R.string.commande_liste_toast_suppr), Toast.LENGTH_SHORT).show();
    }
}
