/*
 * Pas de copyright ni de droit d'auteur           28/01/2026
 * ClientActivite.java
 */
package fr.dolorders.controleur;

import static fr.dolorders.utilitaire.DateUtilitaire.formaterDatePourAffichage;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.ClientService;

/**
 * Activite de gestion et d'affichage de la liste des clients locaux.
 * Respecte les standards de developpement Android du cours.
 *
 * @author Valentin Munier-Génie
 */
public class ClientActivite extends BaseActivite {

    /** Vue de la liste. */
    private ListView listView;

    /** Adaptateur pour la gestion des lignes de clients. */
    private ArrayAdapter<Client> adapter;

    /** Liste des objets clients. */
    private List<Client> listeClients;

    /** Message affiche quand la liste est vide. */
    private TextView txtListeVide;

    /** Entete du tableau. */
    private View layoutHeader;

    /** Champ affichant la date de creation du client. */
    private TextView txtCrea;

    /** Champ affichant le nom du client. */
    private TextView txtNom;

    /** Champ affichant la ville du client. */
    private TextView txtVille;

    /** Champ affichant la date de derniere modification. */
    private TextView txtModif;

    /** Bouton declenchant l'edition du client. */
    private View btnEdit;

    /** Bouton declenchant la suppression du client. */
    private View btnDelete;

    /** Service metier pour la gestion des clients. */
    private ClientService clientService;

    /** Champ de recherche pour conserver la saisie. */
    private EditText editRecherche;

    /**
     * Retourne l'identifiant de la ressource layout de l'activite.
     * @return ID du layout XML.
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.donnee_stockee_client;
    }

    /**
     * Initialise l'activite, les services et la configuration de base.
     * @param savedInstanceState Etat sauvegarde de l'instance.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_clients, R.drawable.ic_client, true);

        listeClients = new ArrayList<>();
        clientService = new ClientService(this);

        initialiserVues();
        configurerFiltrage();
        configurerAdapter();
    }

    /**
     * Configure le filtrage dynamique de la liste via le champ de recherche.
     */
    private void configurerFiltrage() {
        EditText editRecherche = findViewById(R.id.edit_recherche_nom);

        editRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence sequence, int start, int count, int after) {
                // Pas d'action ici
            }

            @Override
            public void onTextChanged(CharSequence sequence, int start, int before, int count) {
                adapter.getFilter().filter(sequence);
            }

            @Override
            public void afterTextChanged(Editable sequence) {
                // Pas d'action ici
            }
        });
    }

    /**
     * Rafraichit la liste des clients a chaque retour sur l'activite.
     */
    @Override
    protected void onResume() {
        super.onResume();
        rafraichirDonnees();
    }

    /**
     * Lie les composants XML aux objets Java.
     */
    private void initialiserVues() {
        listView = findViewById(R.id.listview_clients);
        txtListeVide = findViewById(R.id.txt_liste_vide);
        layoutHeader = findViewById(R.id.layout_header_tableau);
        editRecherche = findViewById(R.id.edit_recherche_nom);
    }

    /**
     * Initialise l'adaptateur pour la liste.
     * Utilise une structure de controle explicite pour le recyclage des vues.
     */
    private void configurerAdapter() {
        this.adapter = new ArrayAdapter<Client>(this, R.layout.item_client_ligne, listeClients) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = initialiserVueLigne(convertView, parent);

                final Client client = getItem(position);
                remplirLigneClient(row, client);

                return row;
            }
        };
        this.listView.setAdapter(adapter);
    }

    /**
     * Gere le recyclage de la vue ou l'inflation du layout XML.
     * @param convertView Vue potentiellement recyclable
     * @param parent Parent pour l'inflation
     * @return La vue de la ligne prete a etre remplie
     */
    private View initialiserVueLigne(View convertView, ViewGroup parent) {
        View row = convertView;

        if (row == null) {
            row = getLayoutInflater().inflate(R.layout.item_client_ligne, parent, false);
        }

        return row;
    }

    /**
     * Met a jour le contenu graphique d'une ligne.
     * @param vue Vue de la ligne
     * @param client Instance du client
     */
    private void remplirLigneClient(View vue, Client client) {
        if (client != null) {

            txtCrea   = vue.findViewById(R.id.txt_date_creation);
            txtNom    = vue.findViewById(R.id.txt_nom_client);
            txtVille  = vue.findViewById(R.id.txt_ville_client);
            txtModif  = vue.findViewById(R.id.txt_date_modif);
            btnEdit   = vue.findViewById(R.id.btn_edit);
            btnDelete = vue.findViewById(R.id.btn_delete);

            txtCrea.setText(formaterDatePourAffichage(client.getTmsSaisie()));
            txtNom.setText(client.getNom());
            txtVille.setText(client.getVille());

            configurerDateModif(txtModif, client.getTmsModifiee());

            btnEdit.setTag(client);
            btnDelete.setTag(client);
        }
    }

    /**
     * Applique la date ou les tirets si vide.
     *
     * @param txt  Le TextView cible
     * @param date La chaine de caracteres de la date
     */
    private void configurerDateModif(TextView txt, String date) {
        if (date == null || date.isEmpty()) {
            txt.setText("—");
        } else {
            txt.setText(formaterDatePourAffichage(date));
        }
    }

    /**
     * Synchronise la liste avec le stockage interne.
     */
    private void rafraichirDonnees() {
        List<Client> nouveauxClients = clientService.recupererTousLesClientsLocaux();
        if (nouveauxClients != null) {
            this.listeClients = nouveauxClients;
            this.adapter.clear();
            this.adapter.addAll(listeClients);

            // Réactiver le filtre
            String recherche = editRecherche.getText().toString();
            if (!recherche.isEmpty()) {
                this.adapter.getFilter().filter(recherche);
            }

            this.adapter.notifyDataSetChanged();
        }
        actualiserInterface();
    }

    /**
     * Gere l'alternance d'affichage entre liste et message vide.
     */
    private void actualiserInterface() {
        if (listeClients.isEmpty()) {
            listView.setVisibility(View.GONE);
            layoutHeader.setVisibility(View.GONE);
            txtListeVide.setVisibility(View.VISIBLE);
        } else {
            listView.setVisibility(View.VISIBLE);
            layoutHeader.setVisibility(View.VISIBLE);
            txtListeVide.setVisibility(View.GONE);
        }
    }

    /**
     * Déclenché par android:onClick sur le bouton d'ajout (Icône Plus).
     */
    public void onClickAjouterClient(View vue) {
        Intent intent = new Intent(this, CreerClientActivite.class);
        lanceurCreationClient.launch(intent);
    }

    // Dans les variables de classe, en haut TODO
    private final ActivityResultLauncher<Intent> lanceurCreationClient =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            Client nouveauClient = (Client) result.getData().getSerializableExtra("nouveau_client");
                            if (nouveauClient != null) {
                                proposerCreationCommande(nouveauClient);
                            }
                        }
                    });

    /**
     * Affiche une popup pour proposer de créer une commande suite à l'ajout.
     * @param client Le client fraîchement créé. TODO
     */
    private void proposerCreationCommande(Client client) {
        rafraichirDonnees();

        new AlertDialog.Builder(this)
                .setTitle("Nouveau client créé")
                .setMessage("Voulez-vous créer une commande immédiatement pour " + client.getNom() + " ?")
                .setPositiveButton("Oui, créer", (dialog, which) -> {
                    // Remplacez 'AjoutCommandeActivite' par le nom réel de votre activité de commande
                    Intent intent = new Intent(this, ChoixArticleActivite.class);
                    intent.putExtra("client_selectionne", client);
                    startActivity(intent);
                })
                .setNegativeButton("Plus tard", null)
                .show();
    }



    /**
     * Declenche par android:onClick sur le bouton edit d'une ligne.
     */
    public void onClickEditerClient(View vue) {
        Client client = (Client) vue.getTag();
        Intent intent = new Intent(this, CreerClientActivite.class);
        intent.putExtra("client_a_modifier", client);
        startActivity(intent);
    }

    /**
     * Declenche par android:onClick sur le bouton delete d'une ligne.
     * Recupere le client via le tag de la vue et affiche la confirmation.
     *
     * @param vue Vue declenchante (ImageButton)
     */
    public void onClickSupprimerClient(View vue) {
        final Client client = (Client) vue.getTag();

        new AlertDialog.Builder(this)
                       .setTitle("Confirmation")
                       .setMessage("Supprimer le client : " + client.getNom())
                       .setPositiveButton("Supprimer", (dialog, which) -> executerSuppression(client))
                       .setNegativeButton("Annuler", null)
                       .show();
    }

    /**
     * Realise la suppression effective dans le stockage et met a jour l'interface.
     *
     * @param client Instance du client a supprimer
     */
    private void executerSuppression(Client client) {
        if (clientService.supprimerClient(client)) {
            adapter.remove(client);
            listeClients.remove(client);

            actualiserInterface();

            Toast.makeText(this, "Client supprimé", Toast.LENGTH_SHORT).show();
        }
    }
}