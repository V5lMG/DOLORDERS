/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ChoixClientActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.ChoixClientService;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.utilitaire.FichierUtilitaire;
import fr.dolorders.utilitaire.JsonUtilitaire;

/**
 * Activité permettant d'afficher une liste de clients (résultat de recherche)
 * et d'en sélectionner un unique pour la commande.
 * @author Xavier Taborda Rodrigo
 */

public class ChoixClientActivite extends BaseActivite {

    public static final String EXTRA_CLIENT_SELECTIONNE = "client_selectionne";

    private ListView listView;
    private ArrayAdapter<Client> adapter;
    private int selectedPosition = -1; // Position de l'élément sélectionné (-1 = aucun)

    // Le Modèle
    private ChoixClientService service;

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_client;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_choix_client_titre, R.mipmap.ic_caddie,true);

        listView = findViewById(R.id.listview_clients);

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

        List<Client> clientsAffiches = service.chargerClientsFiltres(fId, fNom, fAdresse, fCp, fVille, fTel);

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

                // Gestion de la selection et de la couleur du bouton radio
                if (position == selectedPosition) {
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

        if (clientsAffiches.isEmpty()) {
            Toast.makeText(this, "Aucun client ne correspond à votre recherche.", Toast.LENGTH_LONG).show();
        }

        listView.setOnItemClickListener((parent, view, position, id) -> {
            selectedPosition = position;
            adapter.notifyDataSetChanged();
        });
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
        if (selectedPosition == -1) {
            Toast.makeText(this, "Veuillez sélectionner un client dans la liste.", Toast.LENGTH_SHORT).show();
        } else {
            Client clientChoisi = adapter.getItem(selectedPosition);

            Intent intent = new Intent(this, ChoixArticleActivite.class);
            intent.putExtra(EXTRA_CLIENT_SELECTIONNE, clientChoisi);
            startActivity(intent);
        }
    }
}