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
 * Activité affichant l'état des commandes locales (non synchronisées).
 * Permet de filtrer, et d'accéder aux actions (Visualiser, Modifier, Supprimer).
 *
 * @author Xavier Taborda Rodrigo
 */
public class CommandeActivite extends BaseActivite {

    private ListView listView;
    private TextView txtListeVide;
    private View layoutHeader;
    private EditText inputRecherche;

    private ArrayAdapter<Commande> adapter;
    private List<Commande> listeCommandesAffichees;
    private List<Commande> listeCommandesComplete;

    private CommandeService service;

    /**
     * Retourne le layout fourni par vos soins.
     * Assurez-vous que le fichier s'appelle bien donnee_stockee_commande.xml
     *
     * @return identifiant du layout
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.donnee_stockee_commande;
    }

    /**
     * Initialise l'activité : entête, vues, et chargement des données.
     *
     * @param savedInstanceState état sauvegardé
     */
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

    @Override
    protected void onResume() {
        super.onResume();
        rafraichirDonnees();
    }

    /**
     * Récupère les éléments graphiques du XML.
     */
    private void initialiserVues() {
        // Liaison avec les ID définis dans le fichier layout
        listView = findViewById(R.id.listview_commandes);
        txtListeVide = findViewById(R.id.txt_liste_vide);
        layoutHeader = findViewById(R.id.layout_header_tableau);
        inputRecherche = findViewById(R.id.edit_recherche_client);
    }

    private void configurerAdapter() {
        adapter = new ArrayAdapter<Commande>(this, R.layout.item_commande_ligne, listeCommandesAffichees) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.item_commande_ligne, parent, false);
                }

                Commande cmd = getItem(position);
                remplirLigneCommande(convertView, cmd);

                return convertView;
            }
        };
        listView.setAdapter(adapter);
    }

    private void remplirLigneCommande(View view, Commande cmd) {
        if (cmd == null) return;

        TextView txtClient = view.findViewById(R.id.txt_client);
        TextView txtQte = view.findViewById(R.id.txt_quantite);
        TextView txtTotal = view.findViewById(R.id.txt_total);
        TextView txtDate = view.findViewById(R.id.txt_date);

        ImageButton btnVisualiser = view.findViewById(R.id.btn_visualiser);
        ImageButton btnSupprimer = view.findViewById(R.id.btn_supprimer);

        txtClient.setText(cmd.getNomClient());

        // Calcul quantité totale avec le service
        int qteTotale = service.calculerQuantiteTotale(cmd);
        txtQte.setText(String.valueOf(qteTotale));

        txtTotal.setText(String.format(Locale.FRANCE, "%.2f €", cmd.getTotalTTC()));

        // Formatage date (si DateUtilitaire a une méthode formaterDatePourAffichage, sinon on affiche brute)
        txtDate.setText(DateUtilitaire.formaterDatePourAffichageDateSeule(cmd.getDateCommande()));

        // Gestion des actions (Plus tard)
        btnVisualiser.setOnClickListener(v -> onClickVisualiser(cmd));
        btnSupprimer.setOnClickListener(v -> onClickSupprimer(cmd));
    }

    private void configurerFiltrage() {
        inputRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                appliquerFiltre(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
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

    private void rafraichirDonnees() {
        listeCommandesComplete = service.recupererToutesLesCommandesLocales();
        String filtreActuel = inputRecherche.getText().toString();
        appliquerFiltre(filtreActuel);
    }

    private void appliquerFiltre(String filtre) {
        listeCommandesAffichees.clear();

        // Le service filtre la liste complète
        List<Commande> resultats = service.filtrerCommandesParClient(listeCommandesComplete, filtre);
        listeCommandesAffichees.addAll(resultats);

        adapter.notifyDataSetChanged();
        actualiserInterface();
    }

    private void actualiserInterface() {
        if (listeCommandesAffichees.isEmpty()) {
            listView.setVisibility(View.GONE);
            layoutHeader.setVisibility(View.GONE);
            txtListeVide.setVisibility(View.VISIBLE);
        } else {
            listView.setVisibility(View.VISIBLE);
            layoutHeader.setVisibility(View.VISIBLE);
            txtListeVide.setVisibility(View.GONE);
        }
    }

    // --- Actions ---

    public void onClickCreerCommande(View v) {
        // Redirection vers le début du processus de création d'une commande (Recherche client)
        startActivity(new Intent(this, RechercheClientActivite.class));
    }

    private void onClickVisualiser(Commande cmd) {
        Intent intent = new Intent(this, ResumeCommandeActivite.class);
        intent.putExtra("commande_existante", cmd);
        // On indique qu'on ouvre en mode "Visualisation" (Lecture seule au début)
        intent.putExtra("mode_visualisation", true);

        startActivity(intent);
    }

    private void onClickSupprimer(Commande cmd) {
        new AlertDialog.Builder(this)
                .setTitle("Confirmation")
                .setMessage("Voulez-vous vraiment supprimer la commande de " + cmd.getNomClient() + " ?")
                .setPositiveButton("Supprimer", (dialog, which) -> executerSuppression(cmd))
                .setNegativeButton("Annuler", null)
                .show();
    }

    /**
     * Exécute la suppression via le service et met à jour l'interface.
     */
    private void executerSuppression(Commande cmd) {
        if (service.supprimerCommande(cmd)) {
            listeCommandesComplete.remove(cmd);

            adapter.remove(cmd);
            adapter.notifyDataSetChanged();

            actualiserInterface();

            Toast.makeText(this, "Commande supprimée", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Erreur lors de la suppression", Toast.LENGTH_SHORT).show();
        }
    }
}
