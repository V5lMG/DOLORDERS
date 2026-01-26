/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * DonneeAEnvoyerActivite.java
 */
package fr.dolorders.controleur;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import fr.dolorders.R;

/**
 * DonneeAEnvoyerActivite gère l'affichage des files d'attente (Clients et Commandes)
 * avant synchronisation avec Dolibarr.
 */
public class DonneeAEnvoyerActivite extends BaseActivite {

    // --- Vues pour les CLIENTS ---
    private RecyclerView recyclerClients;
    private TextView txtVideClients;
    // Les boutons ont été retirés comme demandé

    // --- Vues pour les COMMANDES ---
    private RecyclerView recyclerCommandes;
    private TextView txtVideCommandes;

    // --- Données Fictives ---
    private List<MockClient> listeClientsFictifs;
    private List<MockCommande> listeCommandesFictives;

    @Override
    protected int getLayoutContenu() {
        return R.layout.donnee_stockee_commande;
    }

    /**
     * Définit la page du manuel d'utilisation associée à cet écran spécifique.
     *
     * @return Le numéro de page (4) correspondant à la documentation de cette fonctionnalité.
     */
    @Override
    protected int getNumeroPageAide() {
        return 8;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Initialisation des vues
        initVues();

        // 2. Initialisation des données de test
        initDonneesFictives();

        // 3. Configuration des RecyclerViews
        configurerRecyclers();

        // 4. Configuration de l'entête avec les ONGLETS
        configurerEntete(0, 0, true,
                v -> afficherListeClients(),   // Action bouton Clients
                v -> afficherListeCommandes()  // Action bouton Commandes
        );

        // 5. État initial : on affiche les clients
        afficherListeClients();
    }

    /**
     * Récupération des éléments graphiques depuis le XML
     */
    private void initVues() {
        // Partie Clients
        recyclerClients = findViewById(R.id.recycler_view_clients);
        txtVideClients = findViewById(R.id.txt_liste_vide);

        // Partie Commandes
        recyclerCommandes = findViewById(R.id.recycler_view_commandes);
        txtVideCommandes = findViewById(R.id.txt_liste_vide_commandes);
    }

    /**
     * Création de fausses données pour le test
     */
    private void initDonneesFictives() {
        // Clients
        listeClientsFictifs = new ArrayList<>();
        listeClientsFictifs.add(new MockClient("Boulangerie Patate", "31000 Toulouse"));
        listeClientsFictifs.add(new MockClient("Garage Michel", "33000 Bordeaux"));
        listeClientsFictifs.add(new MockClient("Coiffure 2000", "75001 Paris"));

        // Commandes
        listeCommandesFictives = new ArrayList<>();
        listeCommandesFictives.add(new MockCommande("CMD-2025-001", "Boulangerie Patate", "150 €"));
        listeCommandesFictives.add(new MockCommande("CMD-2025-002", "Garage Michel", "1 200 €"));
    }

    private void configurerRecyclers() {
        // Clients
        //recyclerClients.setLayoutManager(new LinearLayoutManager(this));
        //recyclerClients.setAdapter(new ClientAdapter(listeClientsFictifs));

        // Commandes
        //recyclerCommandes.setLayoutManager(new LinearLayoutManager(this));
        //recyclerCommandes.setAdapter(new CommandeAdapter(listeCommandesFictives));
    }

    // =========================================================================
    // GESTION DE L'AFFICHAGE (VISIBILITÉ)
    // =========================================================================

    private void afficherListeClients() {
        // Masquer tout ce qui concerne les Commandes
        setVisibiliteGroupeCommandes(false);

        // TODO : Ajouter ici l'affichage du mécanisme de synchronisation (ex: FloatingActionButton ou Menu)

        // Gestion liste vide ou pleine
        if (listeClientsFictifs.isEmpty()) {
            recyclerClients.setVisibility(View.GONE);
            txtVideClients.setVisibility(View.VISIBLE);
        } else {
            recyclerClients.setVisibility(View.VISIBLE);
            txtVideClients.setVisibility(View.GONE);
        }
    }

    private void afficherListeCommandes() {
        // Masquer tout ce qui concerne les Clients
        setVisibiliteGroupeClients(false);

        // TODO : Ajouter ici l'affichage du mécanisme de synchronisation pour les commandes

        // Gestion liste vide ou pleine
        if (listeCommandesFictives.isEmpty()) {
            recyclerCommandes.setVisibility(View.GONE);
            txtVideCommandes.setVisibility(View.VISIBLE);
        } else {
            recyclerCommandes.setVisibility(View.VISIBLE);
            txtVideCommandes.setVisibility(View.GONE);
        }
    }

    private void setVisibiliteGroupeClients(boolean visible) {
        if (recyclerClients != null) recyclerClients.setVisibility(View.GONE);
        if (txtVideClients != null) txtVideClients.setVisibility(View.GONE);
    }

    private void setVisibiliteGroupeCommandes(boolean visible) {
        if (recyclerCommandes != null) recyclerCommandes.setVisibility(View.GONE);
        if (txtVideCommandes != null) txtVideCommandes.setVisibility(View.GONE);
    }

    // =========================================================================
    // LISTENERS XML (android:onClick)
    // =========================================================================
    // Les méthodes sont conservées mais vides pour éviter un crash si le XML les appelle encore

    public void onClickTraiterDonnees(View v) {
        // TODO : Implémenter la logique de synchronisation des clients ici
        Toast.makeText(this, "Fonctionnalité en cours de développement", Toast.LENGTH_SHORT).show();
    }

    public void onClickTraiterCommandes(View v) {
        // TODO : Implémenter la logique de synchronisation des commandes ici
        Toast.makeText(this, "Fonctionnalité en cours de développement", Toast.LENGTH_SHORT).show();
    }

    // =========================================================================
    // CLASSES INTERNES & ADAPTERS (Pour le test sans BDD)
    // =========================================================================

    // --- MOCKS (Objets simples) ---
    private static class MockClient {
        String nom, ville;

        MockClient(String n, String v) {
            nom = n;
            ville = v;
        }
    }

    private static class MockCommande {
        String ref, client, montant;

        MockCommande(String r, String c, String m) {
            ref = r;
            client = c;
            montant = m;
        }
    }

    // --- ADAPTER CLIENT ---
    private class ClientAdapter extends RecyclerView.Adapter<ClientAdapter.Holder> {
        List<MockClient> data;

        ClientAdapter(List<MockClient> d) {
            data = d;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_client, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            MockClient c = data.get(position);
            holder.tvNom.setText(c.nom);
            holder.tvVille.setText(c.ville);
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            TextView tvNom, tvVille;

            Holder(View v) {
                super(v);
                tvNom = v.findViewById(R.id.lbl_nom_client);
                tvVille = v.findViewById(R.id.lbl_ville_client);
            }
        }
    }

    // --- ADAPTER COMMANDE ---
    private class CommandeAdapter extends RecyclerView.Adapter<CommandeAdapter.Holder> {
        List<MockCommande> data;

        CommandeAdapter(List<MockCommande> d) {
            data = d;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            // Note: assurez-vous que item_commande_queue.xml existe bien (ou item_order_queue)
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_commande, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            MockCommande c = data.get(position);
            holder.tvRef.setText(c.ref + " (" + c.client + ")");
            holder.tvMontant.setText(c.montant);
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            TextView tvRef, tvMontant;

            Holder(View v) {
                super(v);
                tvRef = v.findViewById(R.id.lbl_ref_commande);
                tvMontant = v.findViewById(R.id.lbl_montant);
            }
        }
    }
}