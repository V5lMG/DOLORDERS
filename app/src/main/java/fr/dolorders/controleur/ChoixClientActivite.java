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

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.R;

/**
 * Activité permettant d'afficher une liste de clients (résultat de recherche)
 * et d'en sélectionner un unique pour la commande.
 * @author Xavier Taborda Rodrigo
 */

public class ChoixClientActivite extends BaseActivite {

    private ListView listView;
    private ArrayAdapter<Client> adapter;
    private int selectedPosition = -1; // Position de l'élément sélectionné (-1 = aucun)

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_client;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_choix_client_titre, R.mipmap.ic_caddie,true);

        listView = findViewById(R.id.listview_clients);

        // Clients de test
        List<Client> mockClients = new ArrayList<>();
        mockClients.add(new Client("01927", "La petit roulhoute du 12", "11 Rue du Maréchal Leclerc de hautecloque", "11111", "Bordeaux", "0601010101"));
        mockClients.add(new Client("02", "Julien", "Av. des Lilas", "22222", "Bayonne", "0602020202"));
        mockClients.add(new Client("03", "Marie", "Bd du Nord", "33333", "Pau", "0603030303"));
        mockClients.add(new Client("04", "Paul", "Impasse Sud", "44444", "Tarbes", "0604040404"));
        mockClients.add(new Client("05", "Sophie", "Place Centrale", "55555", "Agen", "0605050505"));

        // Configuration de l'Adapter
        // L'Adapter fait le lien entre les données (List<Client>) et l'affichage (ListView).
        // La méthode getView() est appelée pour chaque ligne à afficher à l'écran.
        adapter = new ArrayAdapter<Client>(this, R.layout.item_client_recherche, mockClients) {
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
            // Client clientChoisi = adapter.getItem(selectedPosition);
            // On lance la page des articles
            // Confirmation de l'action
            //Toast.makeText(this, "Client choisi : " + clientChoisi.getNom(), Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(this, ChoixArticleActivite.class);
            startActivity(intent);
        }
    }

    // =========================================================================
    // CLASSE TEMPORAIRE POUR TESTER SANS AVOIR LE FICHIER DEFINISSANT L'OBJET CLIENT
    // =========================================================================
    public static class Client {
        private String id;
        private String nom;
        private String adresse;
        private String cp;
        private String ville;
        private String tel;

        public Client(String id, String nom, String adresse, String cp, String ville, String tel) {
            this.id = id;
            this.nom = nom;
            this.adresse = adresse;
            this.cp = cp;
            this.ville = ville;
            this.tel = tel;
        }

        public String getId() { return id; }
        public String getNom() { return nom; }
        public String getAdresse() { return adresse; }
        public String getCp() { return cp; }
        public String getVille() { return ville; }
        public String getTel() { return tel; }
    }
}