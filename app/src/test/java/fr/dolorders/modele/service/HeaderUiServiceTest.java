/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * HeaderUiServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;

import fr.dolorders.R;

/**
 * Tests unitaires purs (JVM) pour HeaderUiService.
 * Utilise la réflexion pour injecter un Mock de FichierService,
 * car le service instancie sa dépendance en dur dans le constructeur.
 */
public class HeaderUiServiceTest {

    @Mock
    private Context context;

    @Mock
    private TextView titreView;

    @Mock
    private ImageView iconeView;

    @Mock
    private TextView nomUtilisateurView;

    @Mock
    private View containerStandard;

    @Mock
    private View containerOnglets;

    @Mock
    private FichierService fichierService;

    private HeaderUiService headerService;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // 1. Prévention du crash dans le constructeur de FichierService (new FichierService(context))
        when(context.getApplicationContext()).thenReturn(context);

        // 2. Instanciation
        headerService = new HeaderUiService(context);

        // 3. Injection du Mock FichierService via Réflexion
        injecterChampPrive("fichierService", fichierService);
    }

    @Test
    public void appliquerTitreEtIcone_AppliqueRessourcesSiValides() {
        int idTitre = 10;
        int idIcone = 20;

        headerService.appliquerTitreEtIcone(titreView, iconeView, idTitre, idIcone);

        verify(titreView).setText(idTitre);
        verify(iconeView).setImageResource(idIcone);
    }

    @Test
    public void appliquerTitreEtIcone_IgnoreSiResIdZero() {
        headerService.appliquerTitreEtIcone(titreView, iconeView, 0, 0);

        verify(titreView, never()).setText(0);
        verify(iconeView, never()).setImageResource(0);
    }

    @Test
    public void appliquerNomUtilisateur_AfficheNomComplet_SiDonneesPresentes() {
        // Préparation du Mock FichierService
        when(fichierService.getNom()).thenReturn("Wayne");
        when(fichierService.getPrenom()).thenReturn("Bruce");

        // Appel (Note : plus d'Activity en paramètre)
        headerService.appliquerNomUtilisateur(nomUtilisateurView);

        // Vérification
        verify(nomUtilisateurView).setText("Wayne Bruce");
    }

    @Test
    public void appliquerNomUtilisateur_AfficheDefaut_SiDonneesVides() {
        // Préparation du Mock FichierService (Retourne vide)
        when(fichierService.getNom()).thenReturn("");
        when(fichierService.getPrenom()).thenReturn("");

        headerService.appliquerNomUtilisateur(nomUtilisateurView);

        // Vérification que le texte par défaut (R.string...) est utilisé
        verify(nomUtilisateurView).setText(R.string.toolbar_utilisateur_defaut);
    }

    @Test
    public void configurerAffichageBasHeader_AfficheOuMasque() {
        // Test Affichage
        headerService.configurerAffichageBasHeader(containerStandard, true);
        verify(containerStandard).setVisibility(View.VISIBLE);

        // Test Masquage
        headerService.configurerAffichageBasHeader(containerStandard, false);
        verify(containerStandard).setVisibility(View.GONE);
    }

    @Test
    public void activerModeStandard_AfficheTitreMasqueOnglets() {
        headerService.activerModeStandard(containerStandard, containerOnglets);

        verify(containerStandard).setVisibility(View.VISIBLE);
        verify(containerOnglets).setVisibility(View.GONE);
    }

    @Test
    public void activerModeOnglets_AfficheOngletsMasqueTitre() {
        headerService.activerModeOnglets(containerStandard, containerOnglets);

        verify(containerStandard).setVisibility(View.GONE);
        verify(containerOnglets).setVisibility(View.VISIBLE);
    }

    @Test
    public void setVisibilite_NePlantePas_SiVueNulle() {
        // Test de robustesse
        headerService.configurerAffichageBasHeader(null, true);
    }

    private void injecterChampPrive(String nomChamp, Object valeur) throws Exception {
        Field field = HeaderUiService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(headerService, valeur);
    }
}