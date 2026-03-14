package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

import fr.dolorders.utilitaire.CryptoUtilitaire;

public class PreferenceServiceTest {

    @Mock
    private Context context;

    @Mock
    private SharedPreferences sharedPrefs;

    @Mock
    private SharedPreferences.Editor editor;

    private MockedStatic<CryptoUtilitaire> mockedCrypto;
    private PreferenceService service;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        when(context.getApplicationContext()).thenReturn(context);
        when(context.getSharedPreferences(anyString(), anyInt())).thenReturn(sharedPrefs);

        when(sharedPrefs.edit()).thenReturn(editor);
        when(editor.putString(anyString(), anyString())).thenReturn(editor);
        when(editor.putInt(anyString(), anyInt())).thenReturn(editor);
        when(editor.putStringSet(anyString(), any())).thenReturn(editor);
        when(editor.remove(anyString())).thenReturn(editor);

        mockedCrypto = Mockito.mockStatic(CryptoUtilitaire.class);

        service = new PreferenceService(context);
    }

    @After
    public void tearDown() {
        if (mockedCrypto != null) {
            mockedCrypto.close();
        }
    }

    @Test
    public void lireFichier_CasNominal() throws IOException {
        FileInputStream fis = mock(FileInputStream.class);
        when(context.openFileInput("test.json")).thenReturn(fis);

        when(fis.read(any(byte[].class), anyInt(), anyInt()))
                .thenAnswer(invocation -> {
                    byte[] buffer = invocation.getArgument(0);
                    String content = "Ligne1\nLigne2";
                    byte[] contentBytes = content.getBytes();
                    System.arraycopy(contentBytes, 0, buffer, 0, contentBytes.length);
                    return contentBytes.length;
                })
                .thenReturn(-1);

        String resultat = service.lireFichier("test.json");

        assertEquals("Ligne1Ligne2", resultat);
    }

    @Test
    public void ecrireFichier_CasNominal() throws IOException {
        FileOutputStream fos = mock(FileOutputStream.class);
        when(context.openFileOutput("test.json", Context.MODE_PRIVATE)).thenReturn(fos);

        service.ecrireFichier("test.json", "contenu");

        verify(fos).write(any(byte[].class));
        verify(fos).close();
    }

    @Test
    public void sauvegarderIdentite_EnregistreInfosCompletes() {
        service.sauvegarderIdentite("Munier", "Valentin", 123);

        verify(editor).putString("user_nom", "Munier");
        verify(editor).putString("user_prenom", "Valentin");
        verify(editor).putInt("user_id", 123);
        verify(editor).apply();
    }

    @Test
    public void getNomPrenomUtilisateur_FormateCorrectement() {
        when(sharedPrefs.getString("user_nom", "")).thenReturn("Wayne");
        when(sharedPrefs.getString("user_prenom", "")).thenReturn("Bruce");

        assertEquals("Wayne Bruce", service.getNomPrenomUtilisateur());
    }

    @Test
    public void getNomPrenomUtilisateur_RetourneVide_SiChampsVides() {
        when(sharedPrefs.getString("user_nom", "")).thenReturn("");
        when(sharedPrefs.getString("user_prenom", "")).thenReturn("");

        assertEquals("", service.getNomPrenomUtilisateur());
    }

    @Test
    public void sauvegarderToken_ChiffreValeur() {
        String clair = "api_key_123";
        String crypte = "CRYPTED_DATA";

        mockedCrypto.when(() -> CryptoUtilitaire.chiffrer(clair)).thenReturn(crypte);

        service.sauvegarderToken(clair);

        verify(editor).putString("api_token_enc", crypte);
        verify(editor).apply();
    }

    @Test
    public void sauvegarderToken_NeFaitRien_SiNullOuVide() {
        service.sauvegarderToken(null);
        service.sauvegarderToken("");

        verify(editor, never()).putString(eq("api_token_enc"), anyString());
    }

    @Test
    public void getToken_DechiffreSiPresent() {
        String crypte = "CRYPTED_VAL";
        String clair = "secret";

        when(sharedPrefs.getString("api_token_enc", null)).thenReturn(crypte);
        mockedCrypto.when(() -> CryptoUtilitaire.dechiffrer(crypte)).thenReturn(clair);

        assertEquals(clair, service.getToken());
    }

    @Test
    public void getToken_RetourneNull_SiAbsent() {
        when(sharedPrefs.getString("api_token_enc", null)).thenReturn(null);
        assertNull(service.getToken());
    }

    @Test
    @SuppressWarnings("unchecked")
    public void sauvegarderUrlEtHistorique_GereHistoriqueSansDoublon() {
        String url = "http://dolibarr.com";
        Set<String> historiqueExistant = new HashSet<>();
        historiqueExistant.add("http://ancien.com");

        when(sharedPrefs.getStringSet(eq("url_list"), any())).thenReturn(historiqueExistant);

        service.sauvegarderUrlEtHistorique(url);

        verify(editor).putString("current_url", url);
        ArgumentCaptor<Set<String>> captor = ArgumentCaptor.forClass(Set.class);
        verify(editor).putStringSet(eq("url_list"), captor.capture());

        assertTrue(captor.getValue().contains(url));
        assertTrue(captor.getValue().contains("http://ancien.com"));
        assertEquals(2, captor.getValue().size());
    }

    @Test
    public void sauvegarderDerniereSynchro_EnregistreValeur() {
        String date = "2026-02-01 10:00:00";
        service.sauvegarderDerniereSynchro(date);

        verify(editor).putString("derniere_synchro", date);
        verify(editor).apply();
    }

    @Test
    public void getDerniereSynchro_RetourneValeur() {
        String date = "2026-02-01";
        when(sharedPrefs.getString("derniere_synchro", null)).thenReturn(date);

        assertEquals(date, service.getDerniereSynchro());
    }
}