/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * AideUtilitaireTest.java
 */
package fr.dolorders.utilitaire;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetManager;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Classe de test pour les pages d'aides.
 */
public class AideUtilitaireTest {

    @Mock
    Context context;

    @Mock
    AssetManager assetManager;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    // On ajoute un MockStatic pour Intent, Toast, FileProvider et Log
    private MockedStatic<FileProvider> mockedFileProvider;
    private MockedStatic<Toast> mockedToast;
    private MockedStatic<Intent> mockedIntent;
    private MockedStatic<Log> mockedLog;

    @Before
    public void setUp() throws IOException {
        MockitoAnnotations.openMocks(this);

        // Simulation du Context
        when(context.getAssets()).thenReturn(assetManager);
        when(context.getPackageName()).thenReturn("fr.dolorders");
        when(context.getCacheDir()).thenReturn(folder.getRoot());

        // --- MOCKS STATIQUES ---
        mockedFileProvider = mockStatic(FileProvider.class);
        mockedToast = mockStatic(Toast.class);
        mockedIntent = mockStatic(Intent.class);
        mockedLog = mockStatic(Log.class);

        // Config Toast
        Toast toastMock = mock(Toast.class);
        mockedToast.when(() -> Toast.makeText(any(Context.class), anyString(), anyInt()))
                .thenReturn(toastMock);

        // Config Intent.createChooser (Pour éviter qu'il retourne null ou plante)
        Intent intentMock = mock(Intent.class);
        mockedIntent.when(() -> Intent.createChooser(any(), anyString()))
                .thenReturn(intentMock);

        // Config Log (pour ne pas crasher sur Log.e)
        mockedLog.when(() -> Log.e(anyString(), anyString(), any())).thenReturn(0);
    }

    @After
    public void tearDown() {
        // Il est CRUCIAL de fermer tous les mocks statiques
        mockedFileProvider.close();
        mockedToast.close();
        mockedIntent.close();
        mockedLog.close();
    }

    @Test
    public void testOuvrirManuel_Succes() throws IOException {
        // GIVEN
        String fakePdfContent = "PDF";
        when(assetManager.open("manuel.pdf")).thenReturn(new ByteArrayInputStream(fakePdfContent.getBytes()));

        Uri mockUri = mock(Uri.class);
        mockedFileProvider.when(() -> FileProvider.getUriForFile(any(), anyString(), any())).thenReturn(mockUri);

        // WHEN
        AideUtilitaire.ouvrirManuel(context);

        // THEN
        ArgumentCaptor<Intent> intentCaptor = ArgumentCaptor.forClass(Intent.class);
        verify(context).startActivity(intentCaptor.capture());
        mockedToast.verifyNoInteractions();
    }

    @Test
    public void testOuvrirManuel_EchecCopie() throws IOException {
        // GIVEN
        when(assetManager.open("manuel.pdf")).thenThrow(new IOException("Erreur lecture"));

        // WHEN
        AideUtilitaire.ouvrirManuel(context);

        // THEN : On vérifie la chaîne EXACTE présente dans le code "Erreur de copie"
        mockedToast.verify(() -> Toast.makeText(eq(context), eq("Erreur de copie"), eq(Toast.LENGTH_SHORT)));
    }

    @Test
    public void testOuvrirManuel_AucunLecteurPDF() throws IOException {
        // GIVEN
        when(assetManager.open("manuel.pdf")).thenReturn(new ByteArrayInputStream("test".getBytes()));

        Uri mockUri = mock(Uri.class);
        mockedFileProvider.when(() -> FileProvider.getUriForFile(any(), anyString(), any())).thenReturn(mockUri);

        doThrow(new ActivityNotFoundException()).when(context).startActivity(any());

        // WHEN
        AideUtilitaire.ouvrirManuel(context);

        // THEN : On vérifie la chaîne EXACTE présente dans le code "Aucun lecteur PDF"
        mockedToast.verify(() -> Toast.makeText(eq(context), eq("Aucun lecteur PDF"), eq(Toast.LENGTH_SHORT)));
    }
}