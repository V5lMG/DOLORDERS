/*
 * Pas de copyright ni de droit d'auteur           28/01/2026
 * ClientActivite.java
 */
package fr.dolorders.controleur;

import static fr.dolorders.utilitaire.DateUtilitaire.formaterDatePourAffichage;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.service.ClientService;
import fr.dolorders.modele.service.CommandeService;
import fr.dolorders.modele.service.NotificationService;

/**
 * Activite de gestion et d'affichage de la liste des clients locaux.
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

    /** Service metier pour la gestion des commandes. */
    private CommandeService commandeService;

    /** Service de notification pour les popups stylisees. */
    private NotificationService notificationService;

    /** Champ de recherche pour conserver la saisie. */
    private EditText editRecherche;

    /**
     * Retourne l'identifiant de la ressource layout de l'activite.
     *
     * @return ID du layout XML
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.donnee_stockee_client;
    }

    /**
     * Initialise l'activite, les services et la configuration de base.
     *
     * @param savedInstanceState Etat sauvegarde de l'instance
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.menu_clients, R.drawable.ic_client, true);

        listeClients = new ArrayList<>();
        clientService = new ClientService(this);
        commandeService = new CommandeService(this);
        notificationService = new NotificationService(this);

        initialiserVues();
        configurerFiltrage();
        configurerAdapter();
    }

    /**
     * Configure le filtrage dynamique de la liste via le champ de recherche.
     */
    private void configurerFiltrage() {
        editRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence seq, int start, int count, int after) {
                // Pas d'action necessaire
            }

            @Override
            public void onTextChanged(
                    CharSequence seq, int start, int before, int count) {
                adapter.getFilter().filter(seq);
            }

            @Override
            public void afterTextChanged(Editable seq) {
                // Pas d'action necessaire
            }
        });

        editRecherche.setOnEditorActionListener((v, actionId, event) -> {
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
     */
    private void configurerAdapter() {
        this.adapter = new ArrayAdapter<>(
                this,
                R.layout.item_client_ligne,
                listeClients
        ) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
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
     *
     * @param convertView Vue potentiellement recyclable
     * @param parent Parent pour l'inflation
     * @return La vue de la ligne prete a etre remplie
     */
    private View initialiserVueLigne(View convertView, ViewGroup parent) {
        View row = convertView;

        if (row == null) {
            row = getLayoutInflater().inflate(
                    R.layout.item_client_ligne,
                    parent,
                    false
            );
        }

        return row;
    }

    /**
     * Met a jour le contenu graphique d'une ligne.
     *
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
     * @param txt Le TextView cible
     * @param date La chaine de caracteres de la date
     */
    private void configurerDateModif(TextView txt, String date) {
        if (date == null || date.isEmpty()) {
            txt.setText(getString(R.string.generique_tirets));
        } else {
            txt.setText(formaterDatePourAffichage(date));
        }
    }

    /**
     * Synchronise la liste avec le stockage interne.
     */
    private void rafraichirDonnees() {
        List<Client> nouveauxClients = clientService
                .recupererTousLesClientsLocaux();

        if (nouveauxClients != null) {
            this.listeClients = nouveauxClients;
            this.adapter.clear();
            this.adapter.addAll(listeClients);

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
     * Declenche par le bouton d'ajout (Icone Plus).
     *
     * @param vue La vue ayant declenche l'action
     */
    public void onClickAjouterClient(View vue) {
        Intent intent = new Intent(this, CreerClientActivite.class);
        lanceurCreationClient.launch(intent);
    }

    private final ActivityResultLauncher<Intent> lanceurCreationClient =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        boolean estOk = result.getResultCode()
                                == android.app.Activity.RESULT_OK;

                        if (estOk && result.getData() != null) {
                            String extra = getString(
                                    R.string.client_extra_nouveau
                            );
                            Client nvClient = (Client) result.getData()
                                    .getSerializableExtra(extra);

                            if (nvClient != null) {
                                proposerCreationCommande(nvClient);
                            }
                        }
                    }
            );

    /**
     * Affiche une popup pour proposer de creer une commande suite a l'ajout.
     *
     * @param client Le client fraichement cree
     */
    private void proposerCreationCommande(Client client) {
        rafraichirDonnees();

        String msg = getString(
                R.string.dialog_nouveau_client_msg,
                client.getNom()
        );

        notificationService.afficherPopUpClientCree(
                getString(R.string.dialog_nouveau_client_titre),
                msg,
                () -> {
                    Intent intent = new Intent(this, ChoixArticleActivite.class);
                    String extraClient = getString(
                            R.string.choix_article_extra_client
                    );
                    intent.putExtra(extraClient, client);
                    startActivity(intent);
                }
        );
    }

    /**
     * Declenche par le bouton edit d'une ligne.
     *
     * @param vue La vue ayant declenche l'action
     */
    public void onClickEditerClient(View vue) {
        Client client = (Client) vue.getTag();
        Intent intent = new Intent(this, CreerClientActivite.class);
        intent.putExtra(getString(R.string.client_extra_modifier), client);
        startActivity(intent);
    }

    /**
     * Declenche par le bouton delete d'une ligne.
     *
     * @param vue La vue ayant declenche l'action
     */
    public void onClickSupprimerClient(View vue) {
        final Client client = (Client) vue.getTag();
        List<Commande> commandes = commandeService
                .recupererCommandesParClient(client.getId());

        if (!commandes.isEmpty()) {
            afficherPopupConflitCommande(client, commandes);
        } else {
            String msg = getString(
                    R.string.dialog_supprimer_client_msg,
                    client.getNom()
            );

            notificationService.afficherPopUpGeneral(
                    getString(R.string.dialog_confirmation_titre),
                    msg,
                    () -> executerSuppression(client)
            );
        }
    }

    /**
     * Affiche un message d'avertissement si le client possede des commandes.
     *
     * @param client Le client concerne
     * @param commandes La liste des commandes liees
     */
    private void afficherPopupConflitCommande(
            Client client,
            List<Commande> commandes) {

        String intro = getString(
                R.string.dialog_conflit_intro,
                client.getNom(),
                commandes.size()
        );

        notificationService.afficherPopUpListeCommandes(
                getString(R.string.dialog_conflit_titre),
                intro,
                getString(R.string.dialog_conflit_question),
                getString(R.string.btn_tout_supprimer),
                commandes,
                null,
                () -> {
                    for (Commande c : commandes) {
                        commandeService.supprimerCommande(c);
                    }
                    executerSuppression(client);
                }
        );
    }

    /**
     * Realise la suppression dans le stockage et met a jour l'interface.
     *
     * @param client Instance du client a supprimer
     */
    private void executerSuppression(Client client) {
        if (clientService.supprimerClient(client)) {
            adapter.remove(client);
            listeClients.remove(client);

            actualiserInterface();

            String msg = getString(R.string.toast_client_supprime);
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        }
    }
}