/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ChoixClientActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.service.ChoixClientService;
import fr.dolorders.modele.objet.Client;

/**
 * Activité permettant d'afficher une liste de clients (résultat de recherche)
 * et d'en sélectionner un unique pour la commande.
 * @author Xavier Taborda Rodrigo
 */

public class ChoixClientActivite extends BaseActivite {

    public static final String EXTRA_CLIENT_SELECTIONNE = "client_selectionne";

    private ListView listView;
    private ArrayAdapter<Client> adapter;
    private Client clientSelectionne;

    // Le Modèle
    private ChoixClientService service;

    // Logique de tri
    private List<Client> clientsAffiches;
    private String colonneTriActuelle = "NOM"; // Par défaut
    private boolean triAscendant = true;       // Par défaut
    private TextView headerNom,
                     headerAdresse,
                     headerVille,
                     emptyViewClients;

    // Pagination
    private int pageActuelle = 0;
    private TextView txtPagination;
    private Button btnPrecedent,
                   btnSuivant;
    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_client;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_choix_client_titre, R.drawable.ic_caddie,true);

        headerNom = findViewById(R.id.header_nom);
        headerAdresse = findViewById(R.id.header_adresse);
        headerVille = findViewById(R.id.header_ville);
        emptyViewClients = findViewById(R.id.aucun_client);
        listView = findViewById(R.id.listview_clients);

        // Pagination
        txtPagination = findViewById(R.id.txt_pagination);
        btnPrecedent = findViewById(R.id.btn_page_precedente);
        btnSuivant = findViewById(R.id.btn_page_suivante);

        clientsAffiches = new ArrayList<>();
        clientSelectionne = null;

        listView.setEmptyView(emptyViewClients);

        // Initialisation du Service
        service = new ChoixClientService(this);

        // Récupération des filtres depuis l'Intent
        Intent intent = getIntent();
        String fId = intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_ID);
        String fNom = intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_NOM);
        String fAdresse = intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_ADRESSE);
        String fCp = intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_CP);
        String fVille = intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_VILLE);
        String fTel = intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_TEL);

        service.chargerEtFiltrerClients(fId, fNom, fAdresse, fCp, fVille, fTel);

        if (service.estBaseClientsVide()) {
            emptyViewClients.setText(R.string.liste_vide_client_base_vide);
        } else {
            emptyViewClients.setText(R.string.liste_vide_client_recherche);
        }

        // Tri par défaut
        service.trierClients("NOM", true);
        mettreAJourIconesTri();

        // Configuration de l'Adapter
        // L'Adapter fait le lien entre les données (List<Client>) et l'affichage (ListView).
        // La méthode getView() est appelée pour chaque ligne à afficher à l'écran.
        adapter = new ArrayAdapter<Client>(this, R.layout.item_client_recherche, clientsAffiches) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                // Si la case du tableau n'existe pas encore, on la crée
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.item_client_recherche, parent, false);
                }

                Client client = getItem(position);

                // Liaison des champs
                TextView txtNom = convertView.findViewById(R.id.col_nom);
                TextView txtAdresse = convertView.findViewById(R.id.col_adresse);
                TextView txtVille = convertView.findViewById(R.id.col_ville);
                RadioButton radio = convertView.findViewById(R.id.radio_selection);

                // Remplissage avec les données
                if (client != null) {
                    txtNom.setText(client.getNom());
                    txtAdresse.setText(client.getAdresse());
                    txtVille.setText(client.getVille());
                }

                boolean estSelectionne = false;
                if (client != null && clientSelectionne != null) {
                    if (client.getId().equals(clientSelectionne.getId())) {
                        estSelectionne = true;
                    }
                }

                // Gestion de la selection et de la couleur du bouton radio
                if (estSelectionne) {
                    radio.setChecked(true);
                    radio.setButtonTintList(ColorStateList.valueOf(getResources().getColor(R.color.commande_choix_client_vert_radio)));
                } else {
                    radio.setChecked(false);
                    radio.setButtonTintList(ColorStateList.valueOf(getResources().getColor(R.color.noir)));
                }
                convertView.setBackgroundColor(getResources().getColor(R.color.background_screen));

                return convertView;
            }
        };

        listView.setAdapter(adapter);

        miseAJourPagination();

        if (service.getNombreTotalPages() == 1 && clientsAffiches.isEmpty()) {
            Toast.makeText(this, "Aucun client ne correspond à votre recherche.", Toast.LENGTH_LONG).show();
        }

        listView.setOnItemClickListener((parent, view, position, id) -> {
            clientSelectionne = adapter.getItem(position);
            adapter.notifyDataSetChanged();
        });
    }

    // --- Méthodes liées aux clics XML ---
    public void trierParNom(View v) {
        appliquerTri("NOM");
    }

    public void trierParAdresse(View v) {
        appliquerTri("ADRESSE");
    }

    public void trierParVille(View v) {
        appliquerTri("VILLE");
    }

    /**
     * Logique centrale du tri :
     * - Si on clique sur la même colonne : on inverse l'ordre.
     * - Si on change de colonne : on met par défaut en Ascendant.
     */
    private void appliquerTri(String nouvelleColonne) {
        if (colonneTriActuelle.equals(nouvelleColonne)) {
            triAscendant = !triAscendant; // Inverse
        } else {
            colonneTriActuelle = nouvelleColonne;
            triAscendant = true; // Reset à A-Z
        }

        // Appel au modèle
        service.trierClients(colonneTriActuelle, triAscendant);

        pageActuelle = 0;
        miseAJourPagination();
        mettreAJourIconesTri();
    }

    /**
     * Affiche la petite flèche sur la bonne colonne et l'efface sur les autres.
     */
    private void mettreAJourIconesTri() {
        // Reset (0 = aucune icône)
        headerNom.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerAdresse.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerVille.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);

        // Choix de l'icône (Haut ou Bas)
        int icone = triAscendant ? R.drawable.ic_fleche_haut : R.drawable.ic_fleche_bas;

        // Application sur la colonne active
        switch (colonneTriActuelle) {
            case "NOM":
                headerNom.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
                break;
            case "ADRESSE":
                headerAdresse.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
                break;
            case "VILLE":
                headerVille.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
                break;
        }
    }

    /**
     * Gère l'affichage de la pagination :
     * 1. Récupère les clients de la page courante.
     * 2. Met à jour l'adapter.
     * 3. Met à jour les boutons.
     */
    private void miseAJourPagination() {
        List<Client> nouvellePage = service.getClientsPourPage(pageActuelle);

        clientsAffiches.clear();
        clientsAffiches.addAll(nouvellePage);

        adapter.notifyDataSetChanged();

        int totalPages = service.getNombreTotalPages();
        txtPagination.setText(String.format("Page %d / %d", (pageActuelle + 1), totalPages));

        btnPrecedent.setEnabled(pageActuelle > 0);
        btnPrecedent.setAlpha(pageActuelle > 0 ? 1.0f : 0.5f);

        boolean aPageSuivante = (pageActuelle + 1) < totalPages;
        btnSuivant.setEnabled(aPageSuivante);
        btnSuivant.setAlpha(aPageSuivante ? 1.0f : 0.5f);
    }

    // --- Méthodes Pagination XML ---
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
     * Retourne à l'écran de recherche.
     */
    public void retourEtapePrecedente(View v) {
        finish();
    }

    /**
     * Valide la sélection et passe à l'étape suivante (Choix des articles).
     * Vérifie qu'un client a bien été coché.
     */
    public void validerClientSelectionne(View v) {
        if (clientSelectionne == null) {
            Toast.makeText(this, "Veuillez sélectionner un client dans la liste.", Toast.LENGTH_SHORT).show();
        } else {
            // On utilise directement l'objet stocké
            Intent intent = new Intent(this, ChoixArticleActivite.class);
            intent.putExtra(EXTRA_CLIENT_SELECTIONNE, clientSelectionne);
            startActivity(intent);
        }
    }
}