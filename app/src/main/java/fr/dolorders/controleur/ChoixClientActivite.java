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
import fr.dolorders.modele.objet.FiltreRechercheClient;
import fr.dolorders.modele.service.ChoixClientService;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.ResumeCommandeService;

/**
 * Activité permettant d'afficher une liste de clients (résultat de recherche)
 * et d'en sélectionner un unique pour la commande.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ChoixClientActivite extends BaseActivite {

    /** Clé utilisée pour transmettre le client sélectionné dans l'Intent */
    public static final String EXTRA_CLIENT_SELECTIONNE = "client_selectionne";

    /** Liste affichant les clients */
    private ListView listView;

    /** Adaptateur gérant la liaison entre les données et la liste */
    private ArrayAdapter<Client> adapter;

    /** Le client actuellement sélectionné par l'utilisateur */
    private Client clientSelectionne;

    /** Service gérant la logique métier liée aux clients */
    private ChoixClientService service;

    /** Liste des clients affichés dans la page courante */
    private List<Client> clientsAffiches;

    /** Identifiant de la colonne utilisée pour le tri */
    private String colonneTriActuelle = "NOM";

    /** Indicateur du sens du tri (croissant ou décroissant) */
    private boolean triAscendant = true;

    /** En-tête cliquable pour le tri par nom */
    private TextView headerNom;

    /** En-tête cliquable pour le tri par adresse */
    private TextView headerAdresse;

    /** En-tête cliquable pour le tri par ville */
    private TextView headerVille;

    /** Vue affichée lorsque la liste de clients est vide */
    private TextView emptyViewClients;

    /** Index de la page de résultats en cours */
    private int pageActuelle = 0;

    /** Widget texte affichant l'état de la pagination */
    private TextView txtPagination;

    /** Bouton pour revenir à la page précédente */
    private Button btnPrecedent;

    /** Bouton pour passer à la page suivante */
    private Button btnSuivant;

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_client;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_choix_client_titre, R.drawable.ic_caddie,true);

        initialiserVues();
        service = new ChoixClientService(this);

        configurerDonneesInitiales();
        configurerAdapter();
        configurerEcouteurs();

        miseAJourPagination();
        verifierResultatsVides();
    }

    /**
     * Relie les attributs aux composants graphiques du layout.
     */
    private void initialiserVues() {
        headerNom = findViewById(R.id.header_nom);
        headerAdresse = findViewById(R.id.header_adresse);
        headerVille = findViewById(R.id.header_ville);
        emptyViewClients = findViewById(R.id.aucun_client);
        listView = findViewById(R.id.listview_clients);
        txtPagination = findViewById(R.id.txt_pagination);
        btnPrecedent = findViewById(R.id.btn_page_precedente);
        btnSuivant = findViewById(R.id.btn_page_suivante);

        clientsAffiches = new ArrayList<>();
        clientSelectionne = null;
        listView.setEmptyView(emptyViewClients);
    }

    /**
     * Récupère les critères de recherche et lance le filtrage initial.
     */
    private void configurerDonneesInitiales() {
        Intent intent = getIntent();
        
        FiltreRechercheClient filtres = new FiltreRechercheClient(
                intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_ID),
                intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_NOM),
                intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_ADRESSE),
                intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_CP),
                intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_VILLE),
                intent.getStringExtra(RechercheClientActivite.EXTRA_FILTRE_TEL)
        );

        service.chargerEtFiltrerClients(filtres);

        int resIdMessage = service.estBaseClientsVide() ? R.string.liste_vide_client_base_vide : R.string.liste_vide_client_recherche;
        emptyViewClients.setText(resIdMessage);

        service.trierClients(getString(R.string.choix_client_colonne_nom), true);
        mettreAJourIconesTri();
    }

    /**
     * Configure l'adaptateur pour la liste des clients.
     */
    private void configurerAdapter() {
        adapter = new ArrayAdapter<Client>(this, R.layout.item_client_recherche, clientsAffiches) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View vue = convertView;
                if (vue == null) {
                    vue = getLayoutInflater().inflate(R.layout.item_client_recherche, parent, false);
                }

                Client client = getItem(position);
                remplirItemVue(vue, client);

                return vue;
            }
        };
        listView.setAdapter(adapter);
    }

    /**
     * Remplit les champs d'un item de la liste avec les données du client.
     * @param vue Vue de l'item.
     * @param client Objet client à afficher.
     */
    private void remplirItemVue(View vue, Client client) {
        TextView txtNom = vue.findViewById(R.id.col_nom);
        TextView txtAdresse = vue.findViewById(R.id.col_adresse);
        TextView txtVille = vue.findViewById(R.id.col_ville);
        RadioButton radio = vue.findViewById(R.id.radio_selection);

        if (client != null) {
            txtNom.setText(client.getNom());
            txtAdresse.setText(client.getAdresse());
            txtVille.setText(client.getVille());

            boolean estSelectionne = clientSelectionne != null && client.getId().equals(clientSelectionne.getId());
            radio.setChecked(estSelectionne);
            int couleurRadio = estSelectionne ? getResources().getColor(R.color.vert_radio) : getResources().getColor(R.color.noir);
            radio.setButtonTintList(ColorStateList.valueOf(couleurRadio));
        }
        vue.setBackgroundColor(getResources().getColor(R.color.fond_ecran));
    }

    /**
     * Configure le clic sur les éléments de la liste.
     */
    private void configurerEcouteurs() {
        listView.setOnItemClickListener((parent, view, position, id) -> {
            clientSelectionne = adapter.getItem(position);
            adapter.notifyDataSetChanged();
        });
    }

    /**
     * Affiche un message si aucun client ne correspond à la recherche.
     */
    private void verifierResultatsVides() {
        if (service.getNombreTotalPages() == 1 && clientsAffiches.isEmpty()) {
            Toast.makeText(this, getString(R.string.choix_client_toast_aucun_resultat), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Déclenche le tri par nom.
     * @param v Vue cliquée.
     */
    public void trierParNom(View v) {
        appliquerTri(getString(R.string.choix_client_colonne_nom));
    }

    /**
     * Déclenche le tri par adresse.
     * @param v Vue cliquée.
     */
    public void trierParAdresse(View v) {
        appliquerTri(getString(R.string.choix_client_colonne_adresse));
    }

    /**
     * Déclenche le tri par ville.
     * @param v Vue cliquée.
     */
    public void trierParVille(View v) {
        appliquerTri(getString(R.string.choix_client_colonne_ville));
    }

    /**
     * Applique la logique de tri sur une colonne donnée.
     * @param nouvelleColonne Nom de la colonne cible.
     */
    private void appliquerTri(String nouvelleColonne) {
        if (colonneTriActuelle.equals(nouvelleColonne)) {
            triAscendant = !triAscendant;
        } else {
            colonneTriActuelle = nouvelleColonne;
            triAscendant = true;
        }

        service.trierClients(colonneTriActuelle, triAscendant);
        pageActuelle = 0;
        miseAJourPagination();
        mettreAJourIconesTri();
    }

    /**
     * Met à jour les flèches de tri sur les en-têtes de colonnes.
     */
    private void mettreAJourIconesTri() {
        headerNom.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerAdresse.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerVille.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);

        int icone = triAscendant ? R.drawable.ic_fleche_haut : R.drawable.ic_fleche_bas;

        if (colonneTriActuelle.equals(getString(R.string.choix_client_colonne_nom))) {
            headerNom.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        } else if (colonneTriActuelle.equals(getString(R.string.choix_client_colonne_adresse))) {
            headerAdresse.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        } else if (colonneTriActuelle.equals(getString(R.string.choix_client_colonne_ville))) {
            headerVille.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        }
    }

    /**
     * Rafraîchit la liste avec les clients de la page courante.
     */
    private void miseAJourPagination() {
        List<Client> nouvellePage = service.getClientsPourPage(pageActuelle);
        clientsAffiches.clear();
        clientsAffiches.addAll(nouvellePage);
        adapter.notifyDataSetChanged();

        int totalPages = service.getNombreTotalPages();
        txtPagination.setText(String.format(getString(R.string.generique_pagination), (pageActuelle + 1), totalPages));

        configurerBoutonPagination(btnPrecedent, pageActuelle > 0);
        configurerBoutonPagination(btnSuivant, (pageActuelle + 1) < totalPages);
    }

    /**
     * Active ou grise un bouton de pagination.
     * @param btn Le bouton à modifier.
     * @param actif True pour activer, false pour griser.
     */
    private void configurerBoutonPagination(Button btn, boolean actif) {
        btn.setEnabled(actif);
        btn.setAlpha(actif ? 1.0f : 0.5f);
    }

    /**
     * Action pour aller à la page précédente.
     * @param v Vue cliquée.
     */
    public void pagePrecedente(View v) {
        if (pageActuelle > 0) {
            pageActuelle--;
            miseAJourPagination();
        }
    }

    /**
     * Action pour aller à la page suivante.
     * @param v Vue cliquée.
     */
    public void pageSuivante(View v) {
        if (pageActuelle < service.getNombreTotalPages() - 1) {
            pageActuelle++;
            miseAJourPagination();
        }
    }

    /**
     * Revient à l'activité de recherche.
     * @param v Vue cliquée.
     */
    public void retourEtapePrecedente(View v) {
        finish();
    }

    /**
     * Valide le choix du client et passe à la sélection d'article.
     * @param v Vue cliquée.
     */
    public void validerClientSelectionne(View v) {
        if (clientSelectionne == null) {
            Toast.makeText(this, getString(R.string.choix_client_erreur_selection), Toast.LENGTH_SHORT).show();
        } else {
            ResumeCommandeService.reinitialiserCommande();
            Intent intent = new Intent(this, ChoixArticleActivite.class);
            intent.putExtra(EXTRA_CLIENT_SELECTIONNE, clientSelectionne);
            startActivity(intent);
        }
    }
}
