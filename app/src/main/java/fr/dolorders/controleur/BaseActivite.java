package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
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
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import android.graphics.Bitmap;
import android.content.SharedPreferences;

import com.google.android.material.navigation.NavigationView;

import fr.dolorders.R;
import fr.dolorders.utilitaire.UtilitaireReseau;
import fr.dolorders.utilitaire.AideUtilitaire;
import fr.dolorders.modele.Api;

public abstract class BaseActivite extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    protected DrawerLayout widgetTiroir;
    protected NavigationView widgetMenu;
    protected ImageView widgetIconeMenu;
    protected ImageView widgetLogoEntreprise;
    protected ImageView widgetIconeStatutWifi;
    protected ImageView widgetIconePage;
    protected TextView widgetNomUtilisateurCo;
    protected TextView widgetTitrePage;
    protected LinearLayout widgetMenuUtilisateur;

    // Éléments du Header Bas (Standard)
    protected View containerHeaderBas;
    protected View containerTitreStandard;

    // Éléments du Header Bas (Onglets Synchro)
    protected View containerOngletsSynchro;
    protected TextView btnOngletClients;
    protected TextView btnOngletCommandes;

    @LayoutRes
    protected abstract int getLayoutContenu(); // layout spécifique (sans header/footer/drawer)

    // 👇 AJOUT 2 : La méthode abstraite qui force les pages à donner leur numéro
    protected abstract int getNumeroPageAide();
    // 👆 FIN AJOUT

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

    // TODO SharedPreferences pour le nom utilisateur connecte
    // TODO le réseau


    /**
     * Configure l'entête de la page.
     *
     * @param titrePage Le titre (R.string.x) ou 0
     * @param idIcone L'icône (R.drawable.x) ou 0
     * @param afficherBasHeader true pour afficher la ligne du bas, false pour la cacher
     * @param actionClients (Optionnel) Action au clic sur l'onglet Clients.
     * @param actionCommandes (Optionnel) Action au clic sur l'onglet Commandes.
     */
    protected void configurerEntete(int titrePage, int idIcone, boolean afficherBasHeader,
                                    @Nullable View.OnClickListener actionClients,
                                    @Nullable View.OnClickListener actionCommandes) {

        // --- 1. Binding des vues communes ---
        widgetTiroir = findViewById(R.id.drawer_layout);
        widgetMenu = findViewById(R.id.nav_view);
        widgetIconeMenu = findViewById(R.id.menu_hamburger);
        widgetLogoEntreprise = findViewById(R.id.logo_entreprise);

        // --- AJOUT : Lancer le chargement du logo ---
        if (UtilitaireReseau.estConnecte(this)) {
            chargerLogoDolibarr();
        }

        widgetIconeStatutWifi = findViewById(R.id.statut_wifi);
        widgetNomUtilisateurCo = findViewById(R.id.utilisateur_connecte);
        widgetMenuUtilisateur = findViewById(R.id.container_user_dropdown);

        // --- 2. Binding des vues Header Bas ---
        containerHeaderBas = findViewById(R.id.header_bas);
        containerTitreStandard = findViewById(R.id.container_titre_standard);
        widgetIconePage = findViewById(R.id.page_logo);
        widgetTitrePage = findViewById(R.id.page_titre);

        containerOngletsSynchro = findViewById(R.id.container_onglets_synchro);
        btnOngletClients = findViewById(R.id.btn_onglet_clients);
        btnOngletCommandes = findViewById(R.id.btn_onglet_commandes);

        // --- 3. Gestion de l'affichage global du bas ---
        if (containerHeaderBas != null) {
            containerHeaderBas.setVisibility(afficherBasHeader ? View.VISIBLE : View.GONE);
        }

        // SI ON CACHE LE BAS, ON S'ARRÊTE LÀ POUR LE BAS (Pas de crash sur les IDs 0)
        if (afficherBasHeader) {

            // --- 4. Choix du mode : Standard ou Onglets ? ---
            boolean modeOnglets = (actionClients != null && actionCommandes != null);

            if (modeOnglets) {
                // MODE ONGLETS ACTIF
                if (containerTitreStandard != null) containerTitreStandard.setVisibility(View.GONE);
                if (containerOngletsSynchro != null) containerOngletsSynchro.setVisibility(View.VISIBLE);

                // Configuration des clics
                if (btnOngletClients != null) {
                    btnOngletClients.setOnClickListener(v -> {
                        majStyleOnglets(true); // Visuel
                        actionClients.onClick(v);   // Logique
                    });
                }

                if (btnOngletCommandes != null) {
                    btnOngletCommandes.setOnClickListener(v -> {
                        majStyleOnglets(false); // Visuel
                        actionCommandes.onClick(v);   // Logique
                    });
                }

                // Par défaut, on sélectionne Clients
                majStyleOnglets(true);

            } else {
                // MODE STANDARD (Titre + Logo)
                if (containerOngletsSynchro != null) containerOngletsSynchro.setVisibility(View.GONE);
                if (containerTitreStandard != null) containerTitreStandard.setVisibility(View.VISIBLE);

                // SÉCURITÉ : On ne set le texte/image que si l'ID est valide (différent de 0)
                if (widgetTitrePage != null && titrePage != 0) {
                    widgetTitrePage.setText(titrePage);
                }

                if (widgetIconePage != null && idIcone != 0) {
                    widgetIconePage.setImageResource(idIcone);
                }
            }
        }

        // --- 5. Reste de la configuration (User, Wifi, Drawer) ---
        if (widgetNomUtilisateurCo != null) {
            Api api = Api.getInstance(this);
            String prenom = api.getPrenomEnregistre();
            String nom = api.getNomEnregistre();

            if (!prenom.isEmpty() || !nom.isEmpty()) {
                widgetNomUtilisateurCo.setText(prenom + " " + nom);
            } else {
                widgetNomUtilisateurCo.setText(R.string.toolbar_utilisateur_demo); // Valeur par défaut
            }
        }

        if (widgetMenuUtilisateur != null) {
            widgetMenuUtilisateur.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(this, widgetMenuUtilisateur);
                popup.getMenuInflater().inflate(R.menu.menu_deconnexion_utilisateur, popup.getMenu());
                popup.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == R.id.action_deconnexion) {
                        Toast.makeText(this, "Déconnexion...", Toast.LENGTH_SHORT).show();

                        Api.getInstance(this).seDeconnecter();

                        // Redirection vers l'écran de connexion
                        Intent intent = new Intent(this, PortailConnexionActivite.class);

                        // IMPORTANT : On vide la pile d'activités pour empêcher le retour arrière
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

                        startActivity(intent);
                        finish();
                        return true;
                    }
                    return false;
                });
                popup.show();
            });
        }

        boolean estConnecte = UtilitaireReseau.estConnecte(this);
        if (widgetIconeStatutWifi != null) {
            widgetIconeStatutWifi.setImageResource(estConnecte ? R.mipmap.ic_wifi_on : R.mipmap.ic_wifi_off);
        }

        if (widgetIconeMenu != null) {
            widgetIconeMenu.setOnClickListener(v -> widgetTiroir.openDrawer(GravityCompat.START));
        }

        if (widgetMenu != null) {
            widgetMenu.setNavigationItemSelectedListener(this);
        }
    }

    /**
     * Surcharge pour le cas standard (Juste un titre et une icône).
     * Redirige vers la méthode principale avec null pour les actions.
     */
    protected void configurerEntete(int titrePage, int idIcone, boolean afficherBasHeader) {
        // On appelle la version complète en mettant 'null' pour les listeners
        configurerEntete(titrePage, idIcone, afficherBasHeader, null, null);
    }

    /**
     * Change le style des boutons pour montrer lequel est actif.
     * @param isClientsActif true si on est sur l'onglet Clients
     */
    private void majStyleOnglets(boolean isClientsActif) {
        if (btnOngletClients == null || btnOngletCommandes == null) return;

        int couleurBlanc = ContextCompat.getColor(this, R.color.white);
        int couleurBleu = ContextCompat.getColor(this, R.color.primary_blue);

        if (isClientsActif) {
            // Client Actif (Fond Blanc, Texte Bleu)
            btnOngletClients.setBackgroundResource(R.drawable.bg_onglet_actif);
            btnOngletClients.setTextColor(couleurBleu);

            // Commande Inactif (Fond Bleu/Transparent, Texte Blanc)
            btnOngletCommandes.setBackgroundResource(R.drawable.bg_onglet_inactif);
            btnOngletCommandes.setTextColor(couleurBlanc);
        } else {
            // Client Inactif
            btnOngletClients.setBackgroundResource(R.drawable.bg_onglet_inactif);
            btnOngletClients.setTextColor(couleurBlanc);

            // Commande Actif
            btnOngletCommandes.setBackgroundResource(R.drawable.bg_onglet_actif);
            btnOngletCommandes.setTextColor(couleurBleu);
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

    /**
     * Charge le logo depuis l'API et met à jour l'ImageView.
     */
    private void chargerLogoDolibarr() {
        // 1. On demande à l'API de nous donner les infos stockées
        fr.dolorders.modele.Api api = fr.dolorders.modele.Api.getInstance(this);

        String baseUrl = api.getUrlEnregistree();
        String token = api.getTokenEnregistre();

        if (baseUrl == null || token == null) return;

        // 2. Appel à l'API
        api.recupererLogoEntreprise(baseUrl, token, new fr.dolorders.modele.Api.LogoListener() {
            @Override
            public void onLogoRecu(android.graphics.Bitmap bitmap) {
                runOnUiThread(() -> {
                    if (widgetLogoEntreprise != null) {
                        widgetLogoEntreprise.setImageBitmap(bitmap);
                    }
                });
            }

            @Override
            public void onError(String message) {
                // Gérer l'erreur
            }
        });
    }

    public void onClickAide(View v) {
        // 1. On demande à la page en cours : "C'est quoi ton numéro de page ?"
        int page = getNumeroPageAide();

        // 2. On lance l'ouverture du PDF via notre utilitaire
        AideUtilitaire.ouvrirManuel(this, page);
    }
}
