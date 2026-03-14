package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.FiltreRechercheClient;

public class ChoixClientServiceTest {

    @Mock
    private Context context;

    @Mock
    private PreferenceService preferenceServiceMock;

    private ChoixClientService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        when(context.getApplicationContext()).thenReturn(context);
        service = new ChoixClientService(context);
        injecterChampPrive("preferenceService", preferenceServiceMock);
    }

    @Test
    public void chargerEtFiltrerClients_BaseVide_SiFichiersNulsOuVides()
            throws IOException {
        when(preferenceServiceMock.lireFichier(anyString())).thenReturn("[]");
        service.chargerEtFiltrerClients(new FiltreRechercheClient(
                null, null, null, null, null, null));

        assertTrue(service.estBaseClientsVide());
        assertEquals(1, service.getNombreTotalPages());
        assertEquals(0, service.getClientsPourPage(0).size());
    }

    @Test
    public void chargerEtFiltrerClients_ExceptionAttrapeeEtGeree()
            throws IOException {
        when(preferenceServiceMock.lireFichier(anyString()))
                .thenThrow(new RuntimeException("Test Exception"));
        service.chargerEtFiltrerClients(new FiltreRechercheClient(
                null, null, null, null, null, null));

        assertTrue(service.estBaseClientsVide());
    }

    @Test
    public void pagination_RecupereBonnePage_Et_GereDebordement()
            throws IOException {
        when(preferenceServiceMock.lireFichier("clients_local.json"))
                .thenReturn(genererHuitClientsJson());
        when(preferenceServiceMock.lireFichier("clients_importe.json"))
                .thenReturn("[]");

        service.chargerEtFiltrerClients(new FiltreRechercheClient(
                null, null, null, null, null, null));

        List<Client> page0 = service.getClientsPourPage(0);
        List<Client> page1 = service.getClientsPourPage(1);
        List<Client> page2 = service.getClientsPourPage(2);

        assertFalse(service.estBaseClientsVide());
        assertEquals(2, service.getNombreTotalPages());
        assertEquals(7, page0.size());
        assertEquals(1, page1.size());
        assertEquals(0, page2.size());
    }

    @Test
    public void filtrerClients_FiltreParId() throws IOException {
        preparerDonneesFiltres();
        FiltreRechercheClient f = new FiltreRechercheClient(
                "A1", null, null, null, null, null);

        service.chargerEtFiltrerClients(f);

        List<Client> resultats = service.getClientsPourPage(0);
        assertEquals(1, resultats.size());
        assertEquals("A1", resultats.get(0).getId());
    }

    @Test
    public void filtrerClients_FiltreParNom() throws IOException {
        preparerDonneesFiltres();
        FiltreRechercheClient f = new FiltreRechercheClient(
                null, "Alice", null, null, null, null);

        service.chargerEtFiltrerClients(f);

        List<Client> resultats = service.getClientsPourPage(0);
        assertEquals(1, resultats.size());
        assertEquals("Alice", resultats.get(0).getNom());
    }

    @Test
    public void filtrerClients_FiltreParAdresse() throws IOException {
        preparerDonneesFiltres();
        FiltreRechercheClient f = new FiltreRechercheClient(
                null, null, "Rue B", null, null, null);

        service.chargerEtFiltrerClients(f);

        List<Client> resultats = service.getClientsPourPage(0);
        assertEquals(1, resultats.size());
        assertEquals("Bob", resultats.get(0).getNom());
    }

    @Test
    public void filtrerClients_FiltreParCodePostal() throws IOException {
        preparerDonneesFiltres();
        FiltreRechercheClient f = new FiltreRechercheClient(
                null, null, null, "222", null, null);

        service.chargerEtFiltrerClients(f);

        List<Client> resultats = service.getClientsPourPage(0);
        assertEquals(1, resultats.size());
        assertEquals("Alice", resultats.get(0).getNom());
    }

    @Test
    public void filtrerClients_FiltreParVille() throws IOException {
        preparerDonneesFiltres();
        FiltreRechercheClient f = new FiltreRechercheClient(
                null, null, null, null, "Marseille", null);

        service.chargerEtFiltrerClients(f);

        List<Client> resultats = service.getClientsPourPage(0);
        assertEquals(1, resultats.size());
        assertEquals("Bob", resultats.get(0).getNom());
    }

    @Test
    public void filtrerClients_FiltreParTelephone() throws IOException {
        preparerDonneesFiltres();
        FiltreRechercheClient f = new FiltreRechercheClient(
                null, null, null, null, null, "11");

        service.chargerEtFiltrerClients(f);

        List<Client> resultats = service.getClientsPourPage(0);
        assertEquals(1, resultats.size());
        assertEquals("Zoe", resultats.get(0).getNom());
    }

    @Test
    public void trierClients_ParNom_CroissantEtDecroissant()
            throws IOException {
        preparerDonneesFiltres();
        service.chargerEtFiltrerClients(new FiltreRechercheClient(
                null, null, null, null, null, null));

        service.trierClients("NOM", true);
        List<Client> asc = service.getClientsPourPage(0);
        assertEquals("Alice", asc.get(0).getNom());
        assertEquals("Zoe", asc.get(2).getNom());

        service.trierClients("NOM", false);
        List<Client> desc = service.getClientsPourPage(0);
        assertEquals("Zoe", desc.get(0).getNom());
        assertEquals("Alice", desc.get(2).getNom());
    }

    @Test
    public void trierClients_ParAdresse_CroissantEtDecroissant()
            throws IOException {
        preparerDonneesFiltres();
        service.chargerEtFiltrerClients(new FiltreRechercheClient(
                null, null, null, null, null, null));

        service.trierClients("ADRESSE", true);
        List<Client> asc = service.getClientsPourPage(0);
        assertEquals("Rue A", asc.get(0).getAdresse());
        assertEquals("Rue C", asc.get(2).getAdresse());

        service.trierClients("ADRESSE", false);
        List<Client> desc = service.getClientsPourPage(0);
        assertEquals("Rue C", desc.get(0).getAdresse());
        assertEquals("Rue A", desc.get(2).getAdresse());
    }

    @Test
    public void trierClients_ParVille_CroissantEtDecroissant()
            throws IOException {
        preparerDonneesFiltres();
        service.chargerEtFiltrerClients(new FiltreRechercheClient(
                null, null, null, null, null, null));

        service.trierClients("VILLE", true);
        List<Client> asc = service.getClientsPourPage(0);
        assertEquals("Lyon", asc.get(0).getVille());
        assertEquals("Paris", asc.get(2).getVille());

        service.trierClients("VILLE", false);
        List<Client> desc = service.getClientsPourPage(0);
        assertEquals("Paris", desc.get(0).getVille());
        assertEquals("Lyon", desc.get(2).getVille());
    }

    @Test
    public void trierClients_IgnoreSiCritereInconnu() throws IOException {
        preparerDonneesFiltres();
        service.chargerEtFiltrerClients(new FiltreRechercheClient(
                null, null, null, null, null, null));

        List<Client> avantTri = service.getClientsPourPage(0);
        String premierNom = avantTri.get(0).getNom();

        service.trierClients("INCONNU", true);
        List<Client> apresTri = service.getClientsPourPage(0);

        assertEquals(premierNom, apresTri.get(0).getNom());
    }

    private void preparerDonneesFiltres() throws IOException {
        when(preferenceServiceMock.lireFichier("clients_local.json"))
                .thenReturn(genererJsonTestFiltreEtTri());
        when(preferenceServiceMock.lireFichier("clients_importe.json"))
                .thenReturn("[]");
    }

    private String genererHuitClientsJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 1; i <= 8; i++) {
            sb.append("{\"id\":\"C").append(i)
                    .append("\",\"nom_client\":\"Nom").append(i)
                    .append("\",\"adresse\":\"Adr").append(i)
                    .append("\",\"code_postal\":\"7500").append(i)
                    .append("\",\"ville\":\"Ville").append(i)
                    .append("\",\"telephone\":\"010203040").append(i)
                    .append("\"}");
            if (i < 8) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    private String genererJsonTestFiltreEtTri() {
        return "["
                + "{\"id\":\"A1\",\"nom_client\":\"Zoe\",\"adresse\":\"Rue C\","
                + "\"code_postal\":\"111\",\"ville\":\"Paris\","
                + "\"telephone\":\"11\"},"
                + "{\"id\":\"B2\",\"nom_client\":\"Alice\",\"adresse\":\"Rue A\","
                + "\"code_postal\":\"222\",\"ville\":\"Lyon\","
                + "\"telephone\":\"22\"},"
                + "{\"id\":\"C3\",\"nom_client\":\"Bob\",\"adresse\":\"Rue B\","
                + "\"code_postal\":\"333\",\"ville\":\"Marseille\","
                + "\"telephone\":\"33\"}"
                + "]";
    }

    private void injecterChampPrive(String nomChamp, Object valeur)
            throws Exception {
        Field field = ChoixClientService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(service, valeur);
    }
}