package fr.dolorders.modele.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class EntrepriseServiceTest {

    @Mock
    private Context context;

    @Mock
    private RequestQueue requestQueue;

    @Mock
    private EntrepriseService.RappelLogo rappelLogo;

    @Mock
    private PreferenceService preferenceService;

    private MockedStatic<Uri> mockedUri;

    private EntrepriseService service;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        when(context.getApplicationContext()).thenReturn(context);
        when(context.getString(anyInt())).thenReturn("Erreur simulée");

        service = new EntrepriseService(context);

        injecterChampPrive("fileRequete", requestQueue);
        injecterChampPrive("preferenceService", preferenceService);

        mockedUri = Mockito.mockStatic(Uri.class);
        configurerMockUri();

        when(preferenceService.getUrlCourante()).thenReturn("http://api.test");
        when(preferenceService.getToken()).thenReturn("TOKEN_123");
    }

    @After
    public void tearDown() {
        if (mockedUri != null) {
            mockedUri.close();
        }
    }

    @Test
    public void recupererLogo_Succes_ScenarioComplet() throws Exception {
        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> cap1 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(cap1.capture());

        JSONObject jsonInfo = new JSONObject();
        jsonInfo.put("viewimage_url", "/logo.png");
        livrerReponse(cap1.getValue(), jsonInfo);

        ArgumentCaptor<Request> cap2 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue, times(2)).add(cap2.capture());

        Bitmap mockBitmap = mock(Bitmap.class);
        livrerReponse(cap2.getValue(), mockBitmap);

        verify(rappelLogo).enSucces(mockBitmap);
    }

    @Test
    public void recupererLogo_Succes_AvecApiIndex() throws Exception {
        when(preferenceService.getUrlCourante())
                .thenReturn("http://api.test/htdocs/api/index.php/");

        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> cap1 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(cap1.capture());

        JSONObject jsonInfo = new JSONObject();
        jsonInfo.put("viewimage_url", "/logo.png");
        livrerReponse(cap1.getValue(), jsonInfo);

        verify(requestQueue, times(2)).add(any());
        verify(requestQueue).add(any(ImageRequest.class));
    }

    @Test
    public void recupererLogo_Erreur_Prerequis_UrlNulle() {
        when(preferenceService.getUrlCourante()).thenReturn(null);
        service.recupererLogoEntreprise(rappelLogo);
        verify(rappelLogo).enErreur(anyString());
        verify(requestQueue, never()).add(any());
    }

    @Test
    public void recupererLogo_Erreur_Prerequis_UrlVide() {
        when(preferenceService.getUrlCourante()).thenReturn("   ");
        service.recupererLogoEntreprise(rappelLogo);
        verify(rappelLogo).enErreur(anyString());
        verify(requestQueue, never()).add(any());
    }

    @Test
    public void recupererLogo_Erreur_Prerequis_TokenNul() {
        when(preferenceService.getToken()).thenReturn(null);
        service.recupererLogoEntreprise(rappelLogo);
        verify(rappelLogo).enErreur(anyString());
        verify(requestQueue, never()).add(any());
    }

    @Test
    public void recupererLogo_Erreur_Prerequis_TokenVide() {
        when(preferenceService.getToken()).thenReturn(" ");
        service.recupererLogoEntreprise(rappelLogo);
        verify(rappelLogo).enErreur(anyString());
        verify(requestQueue, never()).add(any());
    }

    @Test
    public void recupererLogo_Erreur_InfoLogo_Reseau() throws Exception {
        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> cap1 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(cap1.capture());

        livrerErreur(cap1.getValue(), new VolleyError());

        verify(rappelLogo).enErreur(anyString());
    }

    @Test
    public void recupererLogo_Erreur_InfoLogo_ResponseNulle() throws Exception {
        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> cap1 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(cap1.capture());

        livrerReponse(cap1.getValue(), null);

        verify(rappelLogo).enErreur("Logo non disponible.");
    }

    @Test
    public void recupererLogo_Erreur_InfoLogo_UrlImageVide() throws Exception {
        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> cap1 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(cap1.capture());

        JSONObject jsonVide = new JSONObject();
        livrerReponse(cap1.getValue(), jsonVide);

        verify(rappelLogo).enErreur("Logo non disponible.");
    }

    @Test
    public void recupererLogo_Erreur_ImageLogo_BitmapNul() throws Exception {
        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> cap1 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(cap1.capture());

        JSONObject jsonInfo = new JSONObject();
        jsonInfo.put("viewimage_url", "/logo.png");
        livrerReponse(cap1.getValue(), jsonInfo);

        ArgumentCaptor<Request> cap2 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue, times(2)).add(cap2.capture());

        livrerReponse(cap2.getValue(), null);

        verify(rappelLogo).enErreur("Logo vide.");
    }

    @Test
    public void recupererLogo_Erreur_ImageLogo_Reseau() throws Exception {
        service.recupererLogoEntreprise(rappelLogo);

        ArgumentCaptor<Request> cap1 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue).add(cap1.capture());

        JSONObject jsonInfo = new JSONObject();
        jsonInfo.put("viewimage_url", "/logo.png");
        livrerReponse(cap1.getValue(), jsonInfo);

        ArgumentCaptor<Request> cap2 = ArgumentCaptor.forClass(Request.class);
        verify(requestQueue, times(2)).add(cap2.capture());

        livrerErreur(cap2.getValue(), new VolleyError());

        verify(rappelLogo).enErreur(anyString());
    }

    @Test
    public void recupererLogo_SansCallback_NePlantePas() throws Exception {
        service.recupererLogoEntreprise(null);
        verify(requestQueue).add(any(JsonObjectRequest.class));

        when(preferenceService.getToken()).thenReturn(null);
        service.recupererLogoEntreprise(null);
        verify(requestQueue, times(1)).add(any());
    }

    private void injecterChampPrive(String nomChamp, Object valeur)
            throws Exception {
        Field field = EntrepriseService.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(service, valeur);
    }

    private void configurerMockUri() {
        Uri mockUri = mock(Uri.class);
        Uri.Builder mockBuilder = mock(Uri.Builder.class);

        mockedUri.when(() -> Uri.parse(anyString())).thenReturn(mockUri);
        when(mockUri.buildUpon()).thenReturn(mockBuilder);
        when(mockBuilder.appendPath(anyString())).thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockUri);
        when(mockUri.toString()).thenReturn("http://api.test/info");
    }

    private void livrerReponse(Request<?> req, Object rep) throws Exception {
        Method method = Request.class.getDeclaredMethod(
                "deliverResponse", Object.class
        );
        method.setAccessible(true);
        method.invoke(req, rep);
    }

    private void livrerErreur(Request<?> req, VolleyError err) throws Exception {
        Method method = Request.class.getDeclaredMethod(
                "deliverError", VolleyError.class
        );
        method.setAccessible(true);
        method.invoke(req, err);
    }
}