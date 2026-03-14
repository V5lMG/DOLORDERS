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

import java.util.Locale;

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
 * Activite de base avec layout commun.
 * Gere l'injection du contenu, le header et la surveillance reseau.
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 */
public abstract class BaseActivite extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    /** Tiroir de navigation lateral. */
    protected DrawerLayout widgetTiroir;

    /** Menu de navigation. */
    protected NavigationView widgetMenu;

    /** Icone d'ouverture du tiroir. */
    protected ImageView widgetIconeMenu;

    /** Logo entreprise affiche dans le header. */
    protected ImageView widgetLogoEntreprise;

    /** Icone indiquant le statut du reseau. */
    protected ImageView widgetIconeStatutWifi;

    /** Icone de la page courante. */
    protected ImageView widgetIconePage;

    /** Nom de l'utilisateur connecte. */
    protected TextView widgetNomUtilisateurCo;

    /** Titre de la page courante. */
    protected TextView widgetTitrePage;

    /** Zone du menu utilisateur (deconnexion). */
    protected LinearLayout widgetMenuUtilisateur;

    /** Conteneur inferieur de l'entete. */
    protected View containerHeaderBas;

    /** Conteneur standard du titre. */
    protected View containerTitreStandard;

    /** Conteneur des onglets de synchronisation. */
    protected View containerOngletsSynchro;

    /** Gere l'affichage et les interactions de l'entete de l'application. */
    private HeaderUiService headerUiService;

    /** Controle le menu deroulant de l'utilisateur et la deconnexion. */
    private MenuDeconnexionService menuDeconnexionService;

    /** Pilote la navigation au sein du tiroir lateral gauche. */
    private final MenuNavigationService menuNavigationService =
            new MenuNavigationService();

    /** Surveille l'etat de la connectivite internet de l'appareil. */
    private final ReseauService reseauService = new ReseauService();

    /** Fournit l'acces aux donnees et actions liees aux clients. */
    private ClientService clientService;

    /** Fournit l'acces aux donnees et actions liees aux commandes. */
    private CommandeService commandeService;

    /**
     * Fournit l'identifiant du layout de l'ecran courant.
     *
     * @return L'identifiant de la ressource layout
     */
    @LayoutRes
    protected abstract int getLayoutContenu();

    /**
     * Initialise l'activite et charge le layout conteneur de base.
     *
     * @param savedInstanceState Etat sauvegarde de l'instance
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
     * Demarre la surveillance du reseau et charge le logo si possible.
     */
    @Override
    protected void onStart() {
        super.onStart();

        reseauService.demarrerSurveillance(
                this,
                widgetIconeStatutWifi,
                new ReseauService.RappelReseau() {
                    @Override
                    public void onConnecte() {
                        chargerLogoEntreprise();
                    }
                    @Override
                    public void onDeconnecte() {
                        // Aucun traitement specifique necessaire
                    }
                }
        );
    }

    /**
     * Rafraichit les elements visuels lors de la reprise de l'activite.
     */
    @Override
    protected void onResume() {
        super.onResume();
        actualiserMenu();
    }

    /**
     * Arrete la surveillance reseau pour preserver les ressources.
     */
    @Override
    protected void onStop() {
        super.onStop();
        reseauService.arreterSurveillance();
    }

    /**
     * Injecte le layout specifique a l'ecran dans le conteneur principal.
     */
    private void injecterContenu() {
        FrameLayout container = findViewById(R.id.base_content);
        View contenu = LayoutInflater.from(this)
                .inflate(getLayoutContenu(), container, false);
        container.addView(contenu);
    }

    /**
     * Configure l'entete de l'application et ses fonctionnalites.
     *
     * @param titrePage Identifiant du titre a afficher
     * @param idIcone Identifiant de l'icone de la page
     * @param afficherBasHeader Vrai pour afficher la section inferieure
     */
    public void configurerEntete(
            int titrePage,
            int idIcone,
            boolean afficherBasHeader) {

        binderVuesCommunes();
        binderVuesBasHeader();

        headerUiService.configurerAffichageBasHeader(
                containerHeaderBas,
                afficherBasHeader
        );

        if (afficherBasHeader) {
            headerUiService.activerModeStandard(
                    containerTitreStandard,
                    containerOngletsSynchro
            );
            headerUiService.appliquerTitreEtIcone(
                    widgetTitrePage,
                    widgetIconePage,
                    titrePage,
                    idIcone
            );
        }

        headerUiService.appliquerNomUtilisateur(widgetNomUtilisateurCo);
        menuDeconnexionService.attacherMenuUtilisateur(
                this,
                widgetMenuUtilisateur
        );

        chargerLogoEntreprise();
        configurerDrawer();
    }

    /**
     * Lie les elements principaux de l'interface utilisateur.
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
     * Lie les elements de la partie inferieure de l'entete.
     */
    private void binderVuesBasHeader() {
        containerHeaderBas     = findViewById(R.id.header_bas);
        containerTitreStandard = findViewById(R.id.container_titre_standard);
        widgetIconePage        = findViewById(R.id.page_logo);
        widgetTitrePage        = findViewById(R.id.page_titre);
    }

    /**
     * Parametre les actions d'ouverture et d'ecoute du menu lateral.
     */
    private void configurerDrawer() {
        if (widgetIconeMenu != null) {
            widgetIconeMenu.setOnClickListener(
                    v -> menuNavigationService.ouvrirTiroir(widgetTiroir)
            );
        }

        if (widgetMenu != null) {
            widgetMenu.setNavigationItemSelectedListener(this);
        }
    }

    /**
     * Traite les clics sur les elements du menu de navigation.
     *
     * @param item L'element selectionne
     * @return Vrai si l'action a ete prise en charge
     */
    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        return menuNavigationService.gererNavigation(
                this,
                widgetTiroir,
                item.getItemId()
        );
    }

    /**
     * Recupere et applique le logo de l'entreprise depuis le service.
     */
    private void chargerLogoEntreprise() {
        EntrepriseService service = new EntrepriseService(this);

        service.recupererLogoEntreprise(new EntrepriseService.RappelLogo() {
            @Override
            public void enSucces(Bitmap bitmap) {
                if (widgetLogoEntreprise != null && bitmap != null) {
                    widgetLogoEntreprise.setImageBitmap(bitmap);
                }
                appliquerLogoAuMenu(bitmap);
            }

            @Override
            public void enErreur(String message) {
                // Le logo par defaut reste en place
            }
        });
    }

    /**
     * Met a jour les pastilles de compteur sur le menu de navigation.
     */
    public void actualiserMenu() {
        if (widgetMenu != null) {
            int nbClients = clientService
                    .recupererTousLesClientsLocaux().size();
            int nbCommandes = commandeService
                    .recupererToutesLesCommandesLocales().size();

            actualiserBadgeItem(R.id.nav_clients, nbClients);
            actualiserBadgeItem(R.id.nav_commandes, nbCommandes);
        }
    }

    /**
     * Modifie le texte du badge pour un element precis du menu.
     *
     * @param idItem L'identifiant de l'element du menu
     * @param nombre La valeur a afficher
     */
    private void actualiserBadgeItem(int idItem, int nombre) {
        MenuItem item = widgetMenu.getMenu().findItem(idItem);
        if (item != null && item.getActionView() != null) {
            TextView badge = item.getActionView()
                    .findViewById(R.id.badge_text);

            if (badge != null) {
                String texte = String.format(Locale.getDefault(), "%d", nombre);
                badge.setText(texte);
            }
        }
    }

    /**
     * Place l'image de l'entreprise dans l'entete du menu lateral.
     *
     * @param bitmap L'image a afficher
     */
    private void appliquerLogoAuMenu(Bitmap bitmap) {
        if (widgetMenu != null && widgetMenu.getHeaderCount() > 0) {
            View header = widgetMenu.getHeaderView(0);
            ImageView logoHeaderNav = header.findViewById(
                    R.id.img_logo_header_nav
            );
            if (logoHeaderNav != null && bitmap != null) {
                logoHeaderNav.setImageBitmap(bitmap);
            }
        }
    }

    /**
     * Ouvre le manuel d'utilisation au clic sur l'aide.
     *
     * @param v La vue ayant declenche l'evenement
     */
    public void onClickAide(View v) {
        AideUtilitaire.ouvrirManuel(this);
    }

    /**
     * Force la fermeture du clavier virtuel a l'ecran.
     */
    protected void masquerClavier() {
        View vue = this.getCurrentFocus();
        if (vue != null) {
            InputMethodManager imm = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(vue.getWindowToken(), 0);
            }
        }
    }
}