package fr.dolorders.controller;

import android.content.Intent;
import android.view.MenuItem;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import fr.dolorders.R;
import fr.dolorders.utilitaires.UtilitaireReseau;

/**
 * Classe mère abstraite.
 * Toutes les activités de l'application (sauf Login) doivent hériter de celle-ci.
 * Elle gère l'initialisation de la Toolbar personnalisée.
 */
public abstract class ToolbarMereActivite extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    protected DrawerLayout widgetTiroir;
    protected NavigationView widgetMenu;
    protected ImageView widgetIconeMenu;
    protected ImageView widgetLogoEntreprise;
    protected ImageView widgetIconeStatutWifi;
    protected ImageView widgetIconePage;
    protected TextView widgetNomUtilisateurCo;
    protected TextView widgetTitrePage;
    protected LinearLayout widgetMenuUtilisateur;

    /**
     * Méthode principale pour configurer l'interface commune.
     * À appeler dans le onCreate() des classes filles.
     *
     * @param titrePage     Le titre spécifique de la page (ex: "Création Commande")
     * @param idIcone       L'image spécifique de la page (ex: R.drawable.ic_cart)
     */
    protected void configurerEntete(int titrePage, int idIcone) {
        widgetTiroir = findViewById(R.id.drawer_layout);
        widgetMenu = findViewById(R.id.nav_view);

        // Composants de la toolbar (via le <include>)
        widgetIconeMenu = findViewById(R.id.menu_hamburger);
        widgetLogoEntreprise = findViewById(R.id.logo_entreprise);
        widgetIconeStatutWifi = findViewById(R.id.statut_wifi);
        widgetIconePage = findViewById(R.id.page_logo);
        widgetNomUtilisateurCo = findViewById(R.id.utilisateur_connecte);
        widgetTitrePage = findViewById(R.id.page_titre);

        widgetMenuUtilisateur = findViewById(R.id.container_user_dropdown);

        // Configuration de la Page (paramètres de la méthode)
        widgetTitrePage.setText(titrePage);
        widgetIconePage.setImageResource(idIcone);

        // ----------------------------------------------------------

        // Gestion de l'Utilisateur Connecté
        // TODO: Récupérer le nom de l'utilisateur sauvegardé :
        //   1. Lors du Login (code 200), sauvegarder le nom de l'utilisateur dans une SharedPreferences.
        //   2. Ici, lire la SharedPreferences afin de récupérer ce nom.
        widgetNomUtilisateurCo.setText("Rodrigo"); // Valeur en dur pour le moment

        // ----------------------------------------------------------

        // Gestion du clic sur le nom de l'utilisateur connecte, afin d'afficher le bouton de déconnexion
        widgetMenuUtilisateur.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, widgetMenuUtilisateur);
            popup.getMenuInflater().inflate(R.menu.menu_deconnexion_utilisateur, popup.getMenu());

            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_deconnexion) {
                    // TODO: Appeler la méthode gérant la déconnexion, ICI
                    Toast.makeText(this, "Déconnexion...", Toast.LENGTH_SHORT).show();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        // ----------------------------------------------------------

        // Gestion de l'état du réseau en appelant la classe utilitaire
        boolean estConnecte = UtilitaireReseau.estConnecte(this);
        if (estConnecte) {
            // Si connecté : icône verte
            widgetIconeStatutWifi.setImageResource(R.drawable.icone_wifi_on);
        } else {
            // Si déconnecté : icône rouge
            widgetIconeStatutWifi.setImageResource(R.drawable.icone_wifi_off);
        }

        // ----------------------------------------------------------

        // Gestion du Logo Entreprise (API)
        // TODO: Récupérer le logo présent dans Dolibarr :
        // 1. Appeler la méthode nécessaire de la classe modèle Api (endpoint  : /setup/company )
        // 2. Utiliser une librairie comme Glide ou Picasso pour charger l'URL de l'image dans widgetLogoEntreprise (c'est l'IA qui me l'a dit).

        // ----------------------------------------------------------

        // Ouverture du menu latéral au clic sur l'icone du menu hamburger
        widgetIconeMenu.setOnClickListener(v -> widgetTiroir.openDrawer(GravityCompat.START));

        // Gestion des clics dans le menu (Clients, Commandes...)
        if (widgetMenu != null) {
            widgetMenu.setNavigationItemSelectedListener(this);
        }
    }

    /**
     * Logique de navigation du Menu Latéral.
     * Centralisée ici pour ne pas la répéter dans chaque activité.
     */
    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int id = item.getItemId();

        // Variables qui stockent la destination de l'utilisateur
        Class<?> targetActivity = null;
        String pageName = "";

        if (id == R.id.nav_clients) {
            // targetActivity = (nom de la classe avec l'extention .class); // TODO
            pageName = "Créer un client";
        }
        else if (id == R.id.nav_commandes) {
            targetActivity = OrderFormActivity.class;
            pageName = "Créer une commande";
        }
        else if (id == R.id.nav_envoi_données) {
            // targetActivity = (nom de la classe avec l'extention .class); // TODO
            pageName = "Envoyer les données";
        }
        else if (id == R.id.nav_synchro_données) {
            // targetActivity = (nom de la classe avec l'extention .class); // TODO
            pageName = "Recharger les données";
        }

        if (targetActivity != null) {
            this.getClass(); // renvoie la classe de l'activité actuelle
            if (this.getClass().equals(targetActivity)) {
                Toast.makeText(this, "Vous êtes déjà sur la page : " + pageName, Toast.LENGTH_SHORT).show();
            }
            else {
                Toast.makeText(this, "Vers : " + pageName, Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, targetActivity);
                startActivity(intent);
            }
        }
        widgetTiroir.closeDrawer(GravityCompat.START);
        return true;
    }
}