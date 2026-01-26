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

    private final HeaderUiService headerUiService = new HeaderUiService();
    private final MenuService menuService = new MenuService();
    private final NavigationService navigationService = new NavigationService();
    private final ReseauService reseauService = new ReseauService();


    @LayoutRes
    protected abstract int getLayoutContenu();
    protected abstract int getNumeroPageAide();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_base_drawer);

        injecterContenu();
    }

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

    @Override
    protected void onStop() {
        super.onStop();
        reseauService.arreterSurveillance(this);
    }

    private void injecterContenu() {
        FrameLayout container = findViewById(R.id.base_content);
        View contenu = LayoutInflater.from(this).inflate(getLayoutContenu(), container, false);
        container.addView(contenu);
    }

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
     * Surcharge pour le cas standard (Juste un titre et une icône).
     * Redirige vers la méthode principale avec null pour les actions.
     */
    protected void configurerEntete(int titrePage, int idIcone, boolean afficherBasHeader) {
        // On appelle la version complète en mettant 'null' pour les listeners
        configurerEntete(titrePage, idIcone, afficherBasHeader, null, null);
    }

    private void binderVuesCommunes() {
        widgetTiroir = findViewById(R.id.drawer_layout);
        widgetMenu = findViewById(R.id.nav_view);
        widgetIconeMenu = findViewById(R.id.menu_hamburger);
        widgetLogoEntreprise = findViewById(R.id.logo_entreprise);
        widgetIconeStatutWifi = findViewById(R.id.statut_wifi);
        widgetNomUtilisateurCo = findViewById(R.id.utilisateur_connecte);
        widgetMenuUtilisateur = findViewById(R.id.container_user_dropdown);
    }

    private void binderVuesBasHeader() {
        containerHeaderBas = findViewById(R.id.header_bas);
        containerTitreStandard = findViewById(R.id.container_titre_standard);
        widgetIconePage = findViewById(R.id.page_logo);
        widgetTitrePage = findViewById(R.id.page_titre);

        containerOngletsSynchro = findViewById(R.id.container_onglets_synchro);
        btnOngletClients = findViewById(R.id.btn_onglet_clients);
        btnOngletCommandes = findViewById(R.id.btn_onglet_commandes);
    }

    private void configurerDrawer() {
        if (widgetIconeMenu != null) {
            widgetIconeMenu.setOnClickListener(v -> navigationService.ouvrirTiroir(widgetTiroir));
        }

        if (widgetMenu != null) {
            widgetMenu.setNavigationItemSelectedListener(this);
        }
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        return navigationService.gererNavigation(this, widgetTiroir, item.getItemId());
    }

    /**
     * Charge le logo depuis l'API Dolibarr et met à jour l'ImageView.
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

    public void onClickAide(View v) {

        int page = getNumeroPageAide();

        // Lancement de l'ouverture du PDF via notre utilitaire
        AideUtilitaire.ouvrirManuel(this, page);
    }
}