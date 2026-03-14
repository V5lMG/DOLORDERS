/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ChoixClientActivite.java
 */
package fr.dolorders.controleur;

import android.content.Context;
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
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.objet.FiltreRechercheClient;
import fr.dolorders.modele.service.ChoixClientService;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.ResumeCommandeService;

/**
 * Activite permettant d'afficher une liste de clients (resultat de recherche)
 * et d'en selectionner un unique pour la commande.
 *
 * @author Xavier Taborda Rodrigo
 */
public class ChoixClientActivite extends BaseActivite {

    /** Cle utilisee pour transmettre le client selectionne dans l'Intent. */
    public static final String EXTRA_CLIENT_SELECTIONNE = "client_selectionne";

    /** Liste affichant les clients. */
    private ListView listView;

    /** Adaptateur gerant la liaison entre les donnees et la liste. */
    private ArrayAdapter<Client> adapter;

    /** Le client actuellement selectionne par l'utilisateur. */
    private Client clientSelectionne;

    /** Service gerant la logique metier liee aux clients. */
    private ChoixClientService service;

    /** Liste des clients affiches dans la page courante. */
    private List<Client> clientsAffiches;

    /** Identifiant de la colonne utilisee pour le tri. */
    private String colonneTriActuelle = "NOM";

    /** Indicateur du sens du tri (croissant ou decroissant). */
    private boolean triAscendant = true;

    /** En-tete cliquable pour le tri par nom. */
    private TextView headerNom;

    /** En-tete cliquable pour le tri par adresse. */
    private TextView headerAdresse;

    /** En-tete cliquable pour le tri par ville. */
    private TextView headerVille;

    /** Vue affichee lorsque la liste de clients est vide. */
    private TextView emptyViewClients;

    /** Index de la page de resultats en cours. */
    private int pageActuelle = 0;

    /** Widget texte affichant l'etat de la pagination. */
    private TextView txtPagination;

    /** Bouton pour revenir a la page precedente. */
    private Button btnPrecedent;

    /** Bouton pour passer a la page suivante. */
    private Button btnSuivant;

    /**
     * Fournit l'identifiant du layout de l'ecran courant.
     *
     * @return L'identifiant de la ressource layout
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_client;
    }

    /**
     * Initialise l'activite et charge la liste des clients.
     *
     * @param savedInstanceState Etat sauvegarde de l'instance
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(
                R.string.commande_choix_client_titre,
                R.drawable.ic_caddie,
                true
        );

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
     * Recupere les criteres de recherche et lance le filtrage initial.
     */
    private void configurerDonneesInitiales() {
        Intent intent = getIntent();

        String exId = RechercheClientActivite.EXTRA_FILTRE_ID;
        String exNom = RechercheClientActivite.EXTRA_FILTRE_NOM;
        String exAdr = RechercheClientActivite.EXTRA_FILTRE_ADRESSE;
        String exCp = RechercheClientActivite.EXTRA_FILTRE_CP;
        String exVil = RechercheClientActivite.EXTRA_FILTRE_VILLE;
        String exTel = RechercheClientActivite.EXTRA_FILTRE_TEL;

        FiltreRechercheClient filtres = new FiltreRechercheClient(
                intent.getStringExtra(exId),
                intent.getStringExtra(exNom),
                intent.getStringExtra(exAdr),
                intent.getStringExtra(exCp),
                intent.getStringExtra(exVil),
                intent.getStringExtra(exTel)
        );

        service.chargerEtFiltrerClients(filtres);

        int resIdMsg = service.estBaseClientsVide()
                ? R.string.liste_vide_client_base_vide
                : R.string.liste_vide_client_recherche;
        emptyViewClients.setText(resIdMsg);

        String colNom = getString(R.string.choix_client_colonne_nom);
        service.trierClients(colNom, true);
        mettreAJourIconesTri();
    }

    /**
     * Configure l'adaptateur pour la liste des clients.
     */
    private void configurerAdapter() {
        adapter = new ArrayAdapter<>(
                this,
                R.layout.item_client_recherche,
                clientsAffiches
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
                            R.layout.item_client_recherche,
                            parent,
                            false
                    );
                }

                Client client = getItem(pos);
                remplirItemVue(vue, client);

                return vue;
            }
        };
        listView.setAdapter(adapter);
    }

    /**
     * Remplit les champs d'un item de la liste avec les donnees du client.
     *
     * @param vue Vue de l'item
     * @param client Objet client a afficher
     */
    private void remplirItemVue(View vue, Client client) {
        TextView txtNom = vue.findViewById(R.id.col_nom);
        TextView txtAdresse = vue.findViewById(R.id.col_adresse);
        TextView txtVille = vue.findViewById(R.id.col_ville);
        RadioButton radio = vue.findViewById(R.id.radio_selection);

        Context ctx = vue.getContext();

        if (client != null) {
            txtNom.setText(client.getNom());
            txtAdresse.setText(client.getAdresse());
            txtVille.setText(client.getVille());

            boolean estSelectionne = clientSelectionne != null
                    && client.getId().equals(clientSelectionne.getId());
            radio.setChecked(estSelectionne);

            int vert = ContextCompat.getColor(ctx, R.color.vert_radio);
            int noir = ContextCompat.getColor(ctx, R.color.noir);

            int coulRadio = estSelectionne ? vert : noir;
            radio.setButtonTintList(ColorStateList.valueOf(coulRadio));
        }

        int fond = ContextCompat.getColor(ctx, R.color.fond_ecran);
        vue.setBackgroundColor(fond);
    }

    /**
     * Configure le clic sur les elements de la liste.
     */
    private void configurerEcouteurs() {
        listView.setOnItemClickListener((parent, view, position, id) -> {
            clientSelectionne = adapter.getItem(position);
            adapter.notifyDataSetChanged();
        });
    }

    /**
     * Affiche un message si aucun client ne correspond a la recherche.
     */
    private void verifierResultatsVides() {
        boolean estVide = clientsAffiches.isEmpty();
        if (service.getNombreTotalPages() == 1 && estVide) {
            String msg = getString(R.string.choix_client_toast_aucun_resultat);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Declenche le tri par nom.
     *
     * @param v Vue cliquee
     */
    public void trierParNom(View v) {
        appliquerTri(getString(R.string.choix_client_colonne_nom));
    }

    /**
     * Declenche le tri par adresse.
     *
     * @param v Vue cliquee
     */
    public void trierParAdresse(View v) {
        appliquerTri(getString(R.string.choix_client_colonne_adresse));
    }

    /**
     * Declenche le tri par ville.
     *
     * @param v Vue cliquee
     */
    public void trierParVille(View v) {
        appliquerTri(getString(R.string.choix_client_colonne_ville));
    }

    /**
     * Applique la logique de tri sur une colonne donnee.
     *
     * @param nouvelleColonne Nom de la colonne cible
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
     * Met a jour les fleches de tri sur les en-tetes de colonnes.
     */
    private void mettreAJourIconesTri() {
        headerNom.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerAdresse.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        headerVille.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);

        int icone = triAscendant
                ? R.drawable.ic_fleche_haut
                : R.drawable.ic_fleche_bas;

        String colNom = getString(R.string.choix_client_colonne_nom);
        String colAdr = getString(R.string.choix_client_colonne_adresse);
        String colVil = getString(R.string.choix_client_colonne_ville);

        if (colonneTriActuelle.equals(colNom)) {
            headerNom.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        } else if (colonneTriActuelle.equals(colAdr)) {
            headerAdresse.setCompoundDrawablesWithIntrinsicBounds(
                    0, 0, icone, 0
            );
        } else if (colonneTriActuelle.equals(colVil)) {
            headerVille.setCompoundDrawablesWithIntrinsicBounds(0, 0, icone, 0);
        }
    }

    /**
     * Rafraichit la liste avec les clients de la page courante.
     */
    private void miseAJourPagination() {
        List<Client> nouvellePage = service.getClientsPourPage(pageActuelle);
        clientsAffiches.clear();
        clientsAffiches.addAll(nouvellePage);
        adapter.notifyDataSetChanged();

        int totalPages = service.getNombreTotalPages();
        String txtFormat = getString(R.string.generique_pagination);
        txtPagination.setText(
                String.format(txtFormat, (pageActuelle + 1), totalPages)
        );

        configurerBoutonPagination(btnPrecedent, pageActuelle > 0);
        boolean actifSuivant = (pageActuelle + 1) < totalPages;
        configurerBoutonPagination(btnSuivant, actifSuivant);
    }

    /**
     * Active ou grise un bouton de pagination.
     *
     * @param btn Le bouton a modifier
     * @param actif True pour activer, false pour griser
     */
    private void configurerBoutonPagination(Button btn, boolean actif) {
        btn.setEnabled(actif);
        btn.setAlpha(actif ? 1.0f : 0.5f);
    }

    /**
     * Action pour aller a la page precedente.
     *
     * @param v Vue cliquee
     */
    public void pagePrecedente(View v) {
        if (pageActuelle > 0) {
            pageActuelle--;
            miseAJourPagination();
        }
    }

    /**
     * Action pour aller a la page suivante.
     *
     * @param v Vue cliquee
     */
    public void pageSuivante(View v) {
        if (pageActuelle < service.getNombreTotalPages() - 1) {
            pageActuelle++;
            miseAJourPagination();
        }
    }

    /**
     * Revient a l'activite de recherche.
     *
     * @param v Vue cliquee
     */
    public void retourEtapePrecedente(View v) {
        finish();
    }

    /**
     * Valide le choix du client et passe a la selection d'article.
     *
     * @param v Vue cliquee
     */
    public void validerClientSelectionne(View v) {
        if (clientSelectionne == null) {
            String msg = getString(R.string.choix_client_erreur_selection);
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        } else {
            ResumeCommandeService.reinitialiserCommande();
            Intent intent = new Intent(this, ChoixArticleActivite.class);
            intent.putExtra(EXTRA_CLIENT_SELECTIONNE, clientSelectionne);
            startActivity(intent);
        }
    }
}