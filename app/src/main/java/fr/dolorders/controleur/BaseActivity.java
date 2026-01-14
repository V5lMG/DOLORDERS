package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.LayoutRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import fr.dolorders.R;
import fr.dolorders.utilitaire.UtilitaireReseau;

public abstract class BaseActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    protected DrawerLayout widgetTiroir;
    protected NavigationView widgetMenu;
    protected ImageView widgetIconeMenu;
    protected ImageView widgetLogoEntreprise;
    protected ImageView widgetIconeStatutWifi;
    protected ImageView widgetIconePage;
    protected TextView widgetNomUtilisateurCo;
    protected TextView widgetTitrePage;
    protected LinearLayout widgetMenuUtilisateur;

    @LayoutRes
    protected abstract int getLayoutContenu(); // layout spécifique (sans header/footer/drawer)

    // TODO revoir le code de la header pour les valeurs par défaut

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Layout commun (Header + Footer + Drawer + container)
        setContentView(R.layout.activity_base_drawer);

        // Injection du contenu spécifique dans le container
        FrameLayout container = findViewById(R.id.base_content);
        View contenu = LayoutInflater.from(this).inflate(getLayoutContenu(), container, false);
        container.addView(contenu);
    }

    protected void configurerEntete(int titrePage, int idIcone, boolean afficherBasHeader) {
        widgetTiroir = findViewById(R.id.drawer_layout);
        widgetMenu = findViewById(R.id.nav_view);

        widgetIconeMenu = findViewById(R.id.menu_hamburger);
        widgetLogoEntreprise = findViewById(R.id.logo_entreprise);
        widgetIconeStatutWifi = findViewById(R.id.statut_wifi);
        widgetNomUtilisateurCo = findViewById(R.id.utilisateur_connecte);
        widgetMenuUtilisateur = findViewById(R.id.container_user_dropdown);

        // --- Partie basse du header (bloc complet recommandé)
        View headerBas = findViewById(R.id.header_bas);
        widgetIconePage = findViewById(R.id.page_logo);
        widgetTitrePage = findViewById(R.id.page_titre);

        // Affichage / masquage
        if (headerBas != null) {
            headerBas.setVisibility(afficherBasHeader ? View.VISIBLE : View.GONE);
        } else {
            // fallback si tu n'as pas encore créé header_bas
            if (widgetIconePage != null) widgetIconePage.setVisibility(afficherBasHeader ? View.VISIBLE : View.GONE);
            if (widgetTitrePage != null) widgetTitrePage.setVisibility(afficherBasHeader ? View.VISIBLE : View.GONE);
        }

        // Si on affiche la partie basse, on la configure
        if (afficherBasHeader) {
            if (widgetTitrePage != null) widgetTitrePage.setText(titrePage);
            if (widgetIconePage != null) widgetIconePage.setImageResource(idIcone);
        }

        // User
        widgetNomUtilisateurCo.setText(R.string.toolbar_utilisateur_demo); // TODO SharedPreferences

        // Dropdown user
        widgetMenuUtilisateur.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, widgetMenuUtilisateur);
            popup.getMenuInflater().inflate(R.menu.menu_deconnexion_utilisateur, popup.getMenu());

            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_deconnexion) {
                    Toast.makeText(this, "Déconnexion...", Toast.LENGTH_SHORT).show();
                    return true;
                }
                return false;
            });

            popup.setForceShowIcon(true); // au cas ou
            popup.show();
        });

        // Réseau TODO le modifier en temps réel
        boolean estConnecte = UtilitaireReseau.estConnecte(this);
        widgetIconeStatutWifi.setImageResource(estConnecte
                ? R.mipmap.ic_wifi_on
                : R.mipmap.ic_wifi_off
        );

        // Menu drawer
        widgetIconeMenu.setOnClickListener(v -> widgetTiroir.openDrawer(GravityCompat.START));

        if (widgetMenu != null) {
            widgetMenu.setNavigationItemSelectedListener(this);
        }
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int id = item.getItemId();

        Class<?> targetActivity = null;
        String pageName = "";

        if (id == R.id.nav_clients) {
            targetActivity = ClientActivite.class;
            pageName = "Créer un client";
        } else if (id == R.id.nav_commandes) {
            targetActivity = CommandeActivite.class;
            pageName = "Créer une commande";
        } else if (id == R.id.nav_envoi_donnees) {
            targetActivity = DonneeAEnvoyerActivite.class;
            pageName = "Envoyer les données";
        } else if (id == R.id.nav_synchro_donnees) {
            pageName = "Recharger les données";
        }

        if (targetActivity != null) {
            if (this.getClass().equals(targetActivity)) {
                Toast.makeText(this, "Vous êtes déjà sur la page : " + pageName, Toast.LENGTH_SHORT).show();
            } else {
                Intent intent = new Intent(this, targetActivity);
                startActivity(intent);
            }
        }

        widgetTiroir.closeDrawer(GravityCompat.START);
        return true;
    }
}
