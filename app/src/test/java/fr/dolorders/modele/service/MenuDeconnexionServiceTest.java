package fr.dolorders.modele.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.widget.PopupMenu;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import fr.dolorders.R;

public class MenuDeconnexionServiceTest {

    @Mock
    private Context context;

    @Mock
    private Activity activity;

    @Mock
    private View anchorView;

    @Mock
    private PreferenceService preferenceService;

    private MockedStatic<Toast> mockedToast;
    private Toast mockToast;

    private MenuDeconnexionService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        when(context.getApplicationContext()).thenReturn(context);

        service = new MenuDeconnexionService(context);

        injecterChampPrive("preferenceService", preferenceService);

        mockedToast = Mockito.mockStatic(Toast.class);
        mockToast = mock(Toast.class);
        mockedToast.when(() -> Toast.makeText(any(), anyInt(), anyInt()))
                .thenReturn(mockToast);
    }

    @After
    public void tearDown() {
        if (mockedToast != null) {
            mockedToast.close();
        }
    }

    @Test
    public void attacherMenuUtilisateur_DefinitLeListener() {
        service.attacherMenuUtilisateur(activity, anchorView);
        verify(anchorView).setOnClickListener(any());
    }

    @Test
    public void attacherMenuUtilisateur_VueNulle() {
        service.attacherMenuUtilisateur(activity, null);
        verify(anchorView, never()).setOnClickListener(any());
    }

    @Test
    public void afficherMenu_ConstruitEtAffichePopup() throws Exception {
        try (MockedConstruction<PopupMenu> mockedPopup =
                     Mockito.mockConstruction(PopupMenu.class, (mock, ctx) -> {
                         MenuInflater inflater = mock(MenuInflater.class);
                         Menu menu = mock(Menu.class);
                         when(mock.getMenuInflater()).thenReturn(inflater);
                         when(mock.getMenu()).thenReturn(menu);
                     })) {
            Method m = MenuDeconnexionService.class.getDeclaredMethod(
                    "afficherMenu", Activity.class, View.class);
            m.setAccessible(true);
            m.invoke(service, activity, anchorView);

            PopupMenu popup = mockedPopup.constructed().get(0);
            verify(popup.getMenuInflater()).inflate(anyInt(), any());
            verify(popup).setOnMenuItemClickListener(any());
            verify(popup).show();
        }
    }

    @Test
    public void afficherMenu_ClicDeconnexion_ExecuteDeconnecter()
            throws Exception {
        try (MockedConstruction<PopupMenu> mockedPopup =
                     Mockito.mockConstruction(PopupMenu.class, (mock, ctx) -> {
                         MenuInflater inflater = mock(MenuInflater.class);
                         Menu menu = mock(Menu.class);
                         when(mock.getMenuInflater()).thenReturn(inflater);
                         when(mock.getMenu()).thenReturn(menu);
                     });
             MockedConstruction<Intent> mockedIntent =
                     Mockito.mockConstruction(Intent.class)) {

            Method m = MenuDeconnexionService.class.getDeclaredMethod(
                    "afficherMenu", Activity.class, View.class);
            m.setAccessible(true);
            m.invoke(service, activity, anchorView);

            PopupMenu popup = mockedPopup.constructed().get(0);
            ArgumentCaptor<PopupMenu.OnMenuItemClickListener> cap =
                    ArgumentCaptor.forClass(
                            PopupMenu.OnMenuItemClickListener.class);
            verify(popup).setOnMenuItemClickListener(cap.capture());

            MenuItem itemDeconnexion = mock(MenuItem.class);
            when(itemDeconnexion.getItemId())
                    .thenReturn(R.id.action_deconnexion);

            boolean result = cap.getValue().onMenuItemClick(itemDeconnexion);

            org.junit.Assert.assertTrue(result);
            verify(preferenceService).effacerIdentite();
            verify(preferenceService).effacerToken();
            verify(activity).startActivity(any(Intent.class));
            verify(activity).finish();
        }
    }

    @Test
    public void afficherMenu_ClicAutreItem_NeFaitRien() throws Exception {
        try (MockedConstruction<PopupMenu> mockedPopup =
                     Mockito.mockConstruction(PopupMenu.class, (mock, ctx) -> {
                         MenuInflater inflater = mock(MenuInflater.class);
                         when(mock.getMenuInflater()).thenReturn(inflater);
                         when(mock.getMenu()).thenReturn(mock(Menu.class));
                     })) {
            Method m = MenuDeconnexionService.class.getDeclaredMethod(
                    "afficherMenu", Activity.class, View.class);
            m.setAccessible(true);
            m.invoke(service, activity, anchorView);

            PopupMenu popup = mockedPopup.constructed().get(0);
            ArgumentCaptor<PopupMenu.OnMenuItemClickListener> cap =
                    ArgumentCaptor.forClass(
                            PopupMenu.OnMenuItemClickListener.class);
            verify(popup).setOnMenuItemClickListener(cap.capture());

            MenuItem itemInconnu = mock(MenuItem.class);
            when(itemInconnu.getItemId()).thenReturn(999);

            boolean result = cap.getValue().onMenuItemClick(itemInconnu);

            org.junit.Assert.assertFalse(result);
            verify(preferenceService, never()).effacerIdentite();
        }
    }

    @Test
    public void deconnecter_NettoieEtRedirige() throws Exception {
        try (MockedConstruction<Intent> mockedIntent =
                     Mockito.mockConstruction(Intent.class)) {

            Method method = MenuDeconnexionService.class.getDeclaredMethod(
                    "deconnecter", Activity.class);
            method.setAccessible(true);
            method.invoke(service, activity);

            mockedToast.verify(() -> Toast.makeText(
                    eq(activity), anyInt(), eq(Toast.LENGTH_SHORT)));
            verify(mockToast).show();

            verify(preferenceService).effacerIdentite();
            verify(preferenceService).effacerToken();

            Intent intentCree = mockedIntent.constructed().get(0);
            verify(intentCree).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            verify(activity).startActivity(intentCree);
            verify(activity).finish();
        }
    }

    private void injecterChampPrive(String nomChamp, Object valeur)
            throws Exception {
        Field field = MenuDeconnexionService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(service, valeur);
    }
}