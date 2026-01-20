package fr.dolorders.controleur;

import android.content.Intent;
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

// NOTE : On n'importe pas fr.dolorders.modele.Client pour l'instant
// car on utilise la classe interne définie tout en bas.

public class ChoixClientActivite extends BaseActivite {

    private ListView listView;
    private ArrayAdapter<Client> adapter;

    // Mémorise la ligne sélectionnée (-1 = aucune sélection)
    private int selectedPosition = -1;

    @Override
    protected int getLayoutContenu() {
        return R.layout.commande_choix_client;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(R.string.commande_recherche_client_titre, R.mipmap.ic_caddie,true);

        listView = findViewById(R.id.listview_clients);

        // --- 1. Création des données de test (Mock) ---
        List<Client> mockClients = new ArrayList<>();
        mockClients.add(new Client("01", "Jacques", "12 Rue de la Paix", "11111", "Bordeaux", "0601010101"));
        mockClients.add(new Client("02", "Julien", "Av. des Lilas", "22222", "Bayonne", "0602020202"));
        mockClients.add(new Client("03", "Marie", "Bd du Nord", "33333", "Pau", "0603030303"));
        mockClients.add(new Client("04", "Paul", "Impasse Sud", "44444", "Tarbes", "0604040404"));
        mockClients.add(new Client("05", "Sophie", "Place Centrale", "55555", "Agen", "0605050505"));

        // --- 2. Configuration de l'ArrayAdapter ---
        adapter = new ArrayAdapter<Client>(this, R.layout.item_client_recherche, mockClients) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                // Si la case du tableau n'existe pas encore, on la crée
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.item_client_recherche, parent, false);
                }

                // Récupération du client pour cette ligne
                Client client = getItem(position);

                // Liaison des champs (Binding)
                TextView txtId = convertView.findViewById(R.id.col_id);
                TextView txtNom = convertView.findViewById(R.id.col_nom);
                TextView txtAdresse = convertView.findViewById(R.id.col_adresse);
                TextView txtCp = convertView.findViewById(R.id.col_cp);
                TextView txtVille = convertView.findViewById(R.id.col_ville);
                TextView txtTel = convertView.findViewById(R.id.col_tel);
                RadioButton radio = convertView.findViewById(R.id.radio_selection);

                // Remplissage avec les données
                if (client != null) {
                    txtId.setText(client.getId());
                    txtNom.setText(client.getNom());
                    txtAdresse.setText(client.getAdresse());
                    txtCp.setText(client.getCp());
                    txtVille.setText(client.getVille());
                    txtTel.setText(client.getTel());
                }

                // --- GESTION DE LA SELECTION ---
                // Si l'index de cette ligne correspond à ce qu'on a cliqué
                if (position == selectedPosition) {
                    radio.setChecked(true);
                    convertView.setBackgroundColor(Color.parseColor("#E8F5E9")); // Vert clair
                } else {
                    radio.setChecked(false);
                    convertView.setBackgroundColor(Color.WHITE); // Blanc normal
                }

                return convertView;
            }
        };

        // --- 3. Branchement ---
        listView.setAdapter(adapter);

        // --- 4. Gestion du Clic sur une ligne ---
        listView.setOnItemClickListener((parent, view, position, id) -> {
            selectedPosition = position; // On mémorise la nouvelle position
            adapter.notifyDataSetChanged(); // On redessine la liste pour mettre à jour les couleurs
        });
    }

    // --- Gestion du clic "Retour" ---
    public void retourEtapePrecedente(View v) {
        finish();
    }

    // --- Gestion du clic "Valider" ---
//    public void validerClientSelectionne(View v) {
//        if (selectedPosition == -1) {
//            Toast.makeText(this, "Veuillez sélectionner un client dans la liste.", Toast.LENGTH_SHORT).show();
//        } else {
//            // On récupère l'objet sélectionné
//            Client clientChoisi = adapter.getItem(selectedPosition);
//
//            // Juste pour confirmer
//            Toast.makeText(this, "Client choisi : " + clientChoisi.getNom(), Toast.LENGTH_SHORT).show();
//
//            Intent intent = new Intent(this, ChoixClientActivite.class);
//            startActivity(intent);
//        }
//    }

    // =========================================================================
    // CLASSE TEMPORAIRE POUR TESTER SANS AVOIR LE FICHIER MODELE
    // A SUPPRIMER DEMAIN APRES LE MERGE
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