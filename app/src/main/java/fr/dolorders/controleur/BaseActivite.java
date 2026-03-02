/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * BaseActivite.java
 */
package fr.dolorders.controleur;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import fr.dolorders.R;
import fr.dolorders.modele.service.ClientService;
import fr.dolorders.modele.service.CommandeService;
import fr.dolorders.modele.service.EntrepriseService;
import fr.dolorders.modele.service.HeaderUiService;
import fr.dolorders.modele.service.MenuDeconnexionService;
import fr.dolorders.modele.service.MenuNavigationService;
import fr.dolorders.modele.service.ReseauService;
import fr.dolorders.utilitaire.AideUtilitaire;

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
     * Service UI du header.
     */
    private HeaderUiService headerUiService;


    /**
     * Service du menu utilisateur.
     */
    private MenuDeconnexionService menuDeconnexionService;

    /**
     * Service de navigation du drawer.
     */
    private final MenuNavigationService menuNavigationService = new MenuNavigationService();

    /**
     * Service de surveillance réseau.
     */
    private final ReseauService reseauService = new ReseauService();

    /**
     * Service de gestion des clients.
     */
    private ClientService clientService;

    /**
     * Service de gestion des commandes.
     */
    private CommandeService commandeService;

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
        setContentView(R.layout.base);

        this.headerUiService = new HeaderUiService(this);
        this.menuDeconnexionService = new MenuDeconnexionService(this);
        this.clientService = new ClientService(this);
        this.commandeService = new CommandeService(this);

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
     * Rappel du cycle de vie de l'activité.
     * Déclenche la mise à jour des éléments visuels du menu de navigation,
     * notamment les compteurs (badges) des clients et des commandes.
     */
    @Override
    protected void onResume() {
        super.onResume();
        actualiserMenu();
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
     */
    public void configurerEntete(int titrePage, int idIcone, boolean afficherBasHeader) {

        binderVuesCommunes();
        binderVuesBasHeader();

        headerUiService.configurerAffichageBasHeader(containerHeaderBas, afficherBasHeader);

        if (afficherBasHeader) {
            headerUiService.activerModeStandard(containerTitreStandard, containerOngletsSynchro);
            headerUiService.appliquerTitreEtIcone(widgetTitrePage, widgetIconePage, titrePage, idIcone);
        }

        headerUiService.appliquerNomUtilisateur(widgetNomUtilisateurCo);
        menuDeconnexionService.attacherMenuUtilisateur(this, widgetMenuUtilisateur);

        if (reseauService.estConnecte()) {
            chargerLogoEntreprise();
        }
        configurerDrawer();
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
    }

    /**
     * Configure le drawer et ses événements.
     */
    private void configurerDrawer() {
        if (widgetIconeMenu != null) {
            widgetIconeMenu.setOnClickListener(v -> menuNavigationService.ouvrirTiroir(widgetTiroir));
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
        return menuNavigationService.gererNavigation(this, widgetTiroir, item.getItemId());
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
                appliquerLogoAuMenu(bitmap);
            }

            @Override
            public void enErreur(String message) {
                // logo par défaut
            }
        });
    }

    /**
     * Met à jour les éléments visuels du menu latéral (badges et icônes).
     * Cette méthode gère l'interface utilisateur directement.
     */
    public void actualiserMenu() {
        if (widgetMenu == null) return;

        int nbClients = clientService.recupererTousLesClientsLocaux().size();
        int nbCommandes = commandeService.recupererToutesLesCommandesLocales().size();
        boolean estConnecte = reseauService.estConnecte();

        actualiserBadgeItem(R.id.nav_clients, nbClients);
        actualiserBadgeItem(R.id.nav_commandes, nbCommandes);
    }

    /**
     * Trouve le badge d'un item spécifique et met à jour son texte.
     */
    private void actualiserBadgeItem(int idItem, int nombre) {
        MenuItem item = widgetMenu.getMenu().findItem(idItem);
        if (item != null && item.getActionView() != null) {
            TextView badge = item.getActionView().findViewById(R.id.badge_text);
            if (badge != null) {
                badge.setText(String.valueOf(nombre));
            }
        }
    }

    /**
     * Applique le bitmap du logo à l'ImageView
     * située dans le header du menu latéral.
     */
    private void appliquerLogoAuMenu(Bitmap bitmap) {
        if (widgetMenu != null && widgetMenu.getHeaderCount() > 0) {
            View header = widgetMenu.getHeaderView(0);
            ImageView logoHeaderNav = header.findViewById(R.id.img_logo_header_nav);
            if (logoHeaderNav != null && bitmap != null) {
                logoHeaderNav.setImageBitmap(bitmap);
            }
        }
    }

    /**
     * Gère l'événement de clic sur le bouton d'aide.
     * Déclenche l'ouverture du manuel d'utilisation au format PDF.
     * @param v La vue ayant déclenché l'événement.
     */
    public void onClickAide(View v) {
        // Lancement de l'ouverture du PDF via notre utilitaire
        AideUtilitaire.ouvrirManuel(this);
    }

    /**
     * Masque le clavier virtuel si celui-ci est affiché.
     */
    protected void masquerClavier() {
        View vue = this.getCurrentFocus();
        if (vue != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(vue.getWindowToken(), 0);
            }
        }
    }
}