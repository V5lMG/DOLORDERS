/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * BaseActivite.java
 */
package fr.dolorders.controleur;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import fr.dolorders.R;
import fr.dolorders.modele.service.EntrepriseService;
import fr.dolorders.modele.service.HeaderUiService;
import fr.dolorders.modele.service.MenuService;
import fr.dolorders.modele.service.NavigationService;
import fr.dolorders.modele.service.ReseauService;

/**
 * Activité de base avec layout commun.
 * Gère l'injection du contenu, le header, le
 * drawer, et la surveillance réseau.
 * Les écrans hérités fournissent leur layout
 * via getLayoutContenu().
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 */
public abstract class BaseActivite extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    /**
     * Tiroir de navigation (drawer).
     */
    protected DrawerLayout widgetTiroir;

    /**
     * Menu de navigation.
     */
    protected NavigationView widgetMenu;

    /**
     * Icône d'ouverture du tiroir.
     */
    protected ImageView widgetIconeMenu;

    /**
     * Logo entreprise dans le header.
     */
    protected ImageView widgetLogoEntreprise;

    /**
     * Icône de statut réseau (wifi).
     */
    protected ImageView widgetIconeStatutWifi;

    /**
     * Icône de la page (header bas).
     */
    protected ImageView widgetIconePage;

    /**
     * Nom de l'utilisateur connecté.
     */
    protected TextView widgetNomUtilisateurCo;

    /**
     * Titre de la page (header bas).
     */
    protected TextView widgetTitrePage;

    /**
     * Zone menu utilisateur (dropdown).
     */
    protected LinearLayout widgetMenuUtilisateur;

    /**
     * Conteneur du bas de header.
     */
    protected View containerHeaderBas;

    /**
     * Conteneur titre standard.
     */
    protected View containerTitreStandard;

    /**
     * Conteneur des onglets synchro.
     */
    protected View containerOngletsSynchro;

    /**
     * Onglet "Clients".
     */
    protected TextView btnOngletClients;

    /**
     * Onglet "Commandes".
     */
    protected TextView btnOngletCommandes;

    /**
     * Service UI du header.
     */
    private final HeaderUiService headerUiService =
            new HeaderUiService();

    /**
     * Service du menu utilisateur.
     */
    private final MenuService menuService =
            new MenuService();

    /**
     * Service de navigation du drawer.
     */
    private final NavigationService navigationService =
            new NavigationService();

    /**
     * Service de surveillance réseau.
     */
    private final ReseauService reseauService =
            new ReseauService();

    /**
     * Fournit le layout de contenu.
     *
     * @return resId du layout écran
     */
    @LayoutRes
    protected abstract int getLayoutContenu();

    /**
     * Initialise le layout commun et le contenu.
     *
     * @param savedInstanceState état sauvegardé
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_base_drawer);

        injecterContenu();
    }

    /**
     * Démarre la surveillance réseau.
     * Déclenche le chargement du logo quand
     * la connexion est validée.
     */
    @Override
    protected void onStart() {
        super.onStart();

        reseauService.demarrerSurveillance(this, widgetIconeStatutWifi, new ReseauService.RappelReseau() {
            @Override
            public void onConnecte() {
                chargerLogoEntreprise();
            }
            @Override
            public void onDeconnecte() {
                // rien
            }
        });
    }

    /**
     * Arrête la surveillance réseau.
     */
    @Override
    protected void onStop() {
        super.onStop();
        reseauService.arreterSurveillance(this);
    }

    /**
     * Injecte le layout écran dans le container.
     */
    private void injecterContenu() {
        FrameLayout container = findViewById(R.id.base_content);
        View contenu = LayoutInflater.from(this).inflate(getLayoutContenu(), container, false);
        container.addView(contenu);
    }

    /**
     * Configure l'entête et le drawer.
     *
     * @param titrePage resId du titre
     * @param idIcone resId de l'icône
     * @param afficherBasHeader true si visible
     * @param actionClients action onglet client
     * @param actionCommandes action onglet cmd
     */
    protected void configurerEntete(int titrePage, int idIcone, boolean afficherBasHeader,
                                    View.OnClickListener actionClients,
                                    View.OnClickListener actionCommandes) {

        binderVuesCommunes();
        binderVuesBasHeader();

        headerUiService.configurerAffichageBasHeader(containerHeaderBas, afficherBasHeader);

        if (afficherBasHeader) {
            boolean modeOnglets = (actionClients != null && actionCommandes != null);

            if (modeOnglets) {
                headerUiService.activerModeOnglets(containerTitreStandard, containerOngletsSynchro);
                headerUiService.attacherOnglets(this, btnOngletClients, btnOngletCommandes, actionClients, actionCommandes);
            } else {
                headerUiService.activerModeStandard(containerTitreStandard, containerOngletsSynchro);
                headerUiService.appliquerTitreEtIcone(widgetTitrePage, widgetIconePage, titrePage, idIcone);
            }
        }

        headerUiService.appliquerNomUtilisateur(this, widgetNomUtilisateurCo);
        menuService.attacherMenuUtilisateur(this, widgetMenuUtilisateur);

        if (reseauService.estConnecte()) {
            chargerLogoEntreprise();
        }
        configurerDrawer();
    }

    /**
     * Configure l'entête en mode standard.
     *
     * @param titrePage resId du titre
     * @param idIcone resId de l'icône
     * @param afficherBasHeader true si visible
     */
    protected void configurerEntete(int titrePage, int idIcone, boolean afficherBasHeader) {
        // On appelle la version complète en mettant 'null' pour les listeners
        configurerEntete(titrePage, idIcone, afficherBasHeader, null, null);
    }

    /**
     * Lie les vues communes du layout base.
     */
    private void binderVuesCommunes() {
        widgetTiroir           = findViewById(R.id.drawer_layout);
        widgetMenu             = findViewById(R.id.nav_view);
        widgetIconeMenu        = findViewById(R.id.menu_hamburger);
        widgetLogoEntreprise   = findViewById(R.id.logo_entreprise);
        widgetIconeStatutWifi  = findViewById(R.id.statut_wifi);
        widgetNomUtilisateurCo = findViewById(R.id.utilisateur_connecte);
        widgetMenuUtilisateur  = findViewById(R.id.container_user_dropdown);
    }

    /**
     * Lie les vues du header bas.
     */
    private void binderVuesBasHeader() {
        containerHeaderBas      = findViewById(R.id.header_bas);
        containerTitreStandard  = findViewById(R.id.container_titre_standard);
        widgetIconePage         = findViewById(R.id.page_logo);
        widgetTitrePage         = findViewById(R.id.page_titre);

        containerOngletsSynchro = findViewById(R.id.container_onglets_synchro);
        btnOngletClients        = findViewById(R.id.btn_onglet_clients);
        btnOngletCommandes      = findViewById(R.id.btn_onglet_commandes);
    }

    /**
     * Configure le drawer et ses événements.
     */
    private void configurerDrawer() {
        if (widgetIconeMenu != null) {
            widgetIconeMenu.setOnClickListener(v -> navigationService.ouvrirTiroir(widgetTiroir));
        }

        if (widgetMenu != null) {
            widgetMenu.setNavigationItemSelectedListener(this);
        }
    }

    /**
     * Délègue la navigation via le service dédié.
     *
     * @param item item sélectionné
     * @return true si géré
     */
    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        return navigationService.gererNavigation(this, widgetTiroir, item.getItemId());
    }

    /**
     * Charge le logo et met à jour l'ImageView.
     */
    private void chargerLogoEntreprise() {

        EntrepriseService service = new EntrepriseService(this);

        service.recupererLogoEntreprise(new EntrepriseService.RappelLogo() {
            @Override
            public void enSucces(Bitmap bitmap) {
                if (widgetLogoEntreprise != null) {
                    widgetLogoEntreprise.setImageBitmap(bitmap);
                }
            }

            @Override
            public void enErreur(String message) {
                // logo par défaut
            }
        });
    }
}