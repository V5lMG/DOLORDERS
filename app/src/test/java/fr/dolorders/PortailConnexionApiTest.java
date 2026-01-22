/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * PortailConnexionApiTest.java
 */
package fr.dolorders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.anyInt;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;

import fr.dolorders.modele.PortailConnexionApi;
import fr.dolorders.modele.objet.Api;
import fr.dolorders.modele.objet.Utilisateur;
import fr.dolorders.utilitaire.FichierUtilitaire;

/**
 * Tests unitaires pour le Modèle de Connexion.
 * <p>
 * Ce test valide l'orchestration complexe :
 * 1. Appel API Login
 * 2. Si succès -> Sauvegarde Token (Static)
 * 3. Appel API User
 * 4. Si succès -> Retour Interface
 * </p>
 */
public class PortailConnexionApiTest {

    @Mock
    private Context context;

    @Mock
    private Api mockApi;

    @Mock
    private PortailConnexionApi.ConnexionListener mockListener;

    @Mock
    private PortailConnexionApi.LogoListener mockLogoListener;

    // Permet de mocker les méthodes statiques de FichierUtilitaire
    private MockedStatic<FichierUtilitaire> mockedFichierUtilitaire;

    private PortailConnexionApi portailConnexionApi;

    private MockedStatic<Base64> mockedBase64;

    private MockedStatic<BitmapFactory> mockedBitmapFactory;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // 1. Initialisation de la classe à tester
        portailConnexionApi = new PortailConnexionApi(context);

        // 2. INJECTION DU MOCK API (via Réflexion)
        // Comme le constructeur fait "new Api()", on doit écraser cette instance
        // pour que le code utilise notre mockApi.
        Field fieldApi = PortailConnexionApi.class.getDeclaredField("api");
        fieldApi.setAccessible(true);
        fieldApi.set(portailConnexionApi, mockApi);

        // 3. MOCK STATIQUE DE FICHIER UTILITAIRE
        // Cela empêche le vrai code de FichierUtilitaire de s'exécuter (ce qui crasherait sans contexte Android)
        // et nous permet de vérifier que les méthodes ont bien été appelées.
        mockedFichierUtilitaire = mockStatic(FichierUtilitaire.class);

        // --- NOUVEAU : On mock les classes Android ---
        mockedBase64 = mockStatic(Base64.class);
        mockedBitmapFactory = mockStatic(BitmapFactory.class);
    }

    @After
    public void tearDown() {
        // Très important : fermer le mock statique après chaque test pour éviter les fuites de mémoire
        mockedFichierUtilitaire.close();
        mockedBase64.close();
        mockedBitmapFactory.close();
    }

    /**
     * SCÉNARIO NOMINAL : Tout se passe bien.
     * Login OK -> Token Sauvegardé -> User Récupéré -> Succès renvoyé.
     */
    @Test
    public void seConnecter_ScenarioSucces_SauvegardeTokenEtRetourneUser() throws Exception {
        // --- ETAPE 1 : Lancement de la connexion ---
        portailConnexionApi.seConnecter("http://url", "admin", "password", mockListener);

        // Capture du listener passé à l'API pour le Login (premier appel)
        ArgumentCaptor<Api.ApiJsonListener> loginListenerCaptor = ArgumentCaptor.forClass(Api.ApiJsonListener.class);
        verify(mockApi).executeRequestJsonObject(eq("http://url"), any(), anyString(), loginListenerCaptor.capture());

        // --- ETAPE 2 : Simulation de la réponse Login positive ---
        // On fabrique un JSON de réponse Dolibarr standard
        JSONObject jsonLoginSuccess = new JSONObject();
        JSONObject successContent = new JSONObject();
        successContent.put("code", 200);
        successContent.put("token", "MON_SUPER_TOKEN");
        jsonLoginSuccess.put("success", successContent);

        // On déclenche le "onSuccess" manuellement
        loginListenerCaptor.getValue().onSuccess(jsonLoginSuccess);

        // VÉRIFICATION INTERMÉDIAIRE :
        // Le code doit avoir sauvegardé le token via FichierUtilitaire
        mockedFichierUtilitaire.verify(() ->
                FichierUtilitaire.stockerTokenSecurise(context, "MON_SUPER_TOKEN")
        );
        // Le code doit avoir sauvegardé l'URL
        mockedFichierUtilitaire.verify(() ->
                FichierUtilitaire.sauvegarderUrlEtHistorique(context, "http://url")
        );

        // --- ETAPE 3 : Simulation de la récupération User ---
        // Le code a dû lancer automatiquement la 2ème requête (getUser)
        ArgumentCaptor<Api.ApiJsonArrayListener> userListenerCaptor = ArgumentCaptor.forClass(Api.ApiJsonArrayListener.class);
        verify(mockApi).executeRequestJsonArray(eq("http://url"), eq("MON_SUPER_TOKEN"), anyString(), userListenerCaptor.capture());

        // On fabrique un JSON de réponse User
        JSONArray jsonUserArray = new JSONArray();
        JSONObject userJson = new JSONObject();
        userJson.put("lastname", "Bond");
        userJson.put("firstname", "James");
        jsonUserArray.put(userJson);

        // On déclenche le "onSuccess" de la deuxième requête
        userListenerCaptor.getValue().onSuccess(jsonUserArray);

        // --- ETAPE 4 : Vérification Finale ---
        // 1. L'identité doit être sauvegardée
        mockedFichierUtilitaire.verify(() ->
                FichierUtilitaire.sauvegarderIdentite(context, "Bond", "James")
        );
        // 2. Le listener final doit recevoir l'objet Utilisateur
        verify(mockListener).onSucces(any(Utilisateur.class));
    }

    /**
     * SCÉNARIO ERREUR : Mauvais mot de passe.
     * Le serveur répond 200 (HTTP) mais le code Dolibarr n'est pas 200.
     */
    @Test
    public void seConnecter_EchecMotDePasse_RetourneErreur() throws Exception {
        portailConnexionApi.seConnecter("http://url", "bad", "bad", mockListener);

        ArgumentCaptor<Api.ApiJsonListener> captor = ArgumentCaptor.forClass(Api.ApiJsonListener.class);
        verify(mockApi).executeRequestJsonObject(anyString(), any(), anyString(), captor.capture());

        // JSON réponse échec (ex: code 503 ou autre)
        JSONObject jsonEchec = new JSONObject();
        JSONObject content = new JSONObject();
        content.put("code", 401); // Unauthorized
        content.put("message", "Bad password");
        jsonEchec.put("success", content);

        // Simulation réponse
        captor.getValue().onSuccess(jsonEchec);

        // Vérifications
        verify(mockListener).onErreur(org.mockito.ArgumentMatchers.contains("Bad password"));

        // On vérifie surtout qu'on n'a PAS essayé de récupérer l'utilisateur ensuite
        verify(mockApi, never()).executeRequestJsonArray(anyString(), anyString(), anyString(), any());
    }

    /**
     * SCÉNARIO ERREUR : API inaccessible (Réseau).
     */
    @Test
    public void seConnecter_ErreurReseauImmediate_RetourneErreur() {
        portailConnexionApi.seConnecter("http://url", "login", "pwd", mockListener);

        ArgumentCaptor<Api.ApiJsonListener> captor = ArgumentCaptor.forClass(Api.ApiJsonListener.class);
        verify(mockApi).executeRequestJsonObject(anyString(), any(), anyString(), captor.capture());

        // Simulation erreur Volley
        captor.getValue().onError("Serveur down");

        verify(mockListener).onErreur(org.mockito.ArgumentMatchers.contains("Serveur down"));
    }

    /**
     * Test de récupération du logo.
     * Note : On ne teste que l'envoi de la requête. 
     * Tester le décodage Bitmap est impossible en test unitaire simple (nécessite Robolectric).
     */
    @Test
    public void recupererLogo_TokenPresent_LanceRequete() {
        // On simule qu'un token existe
        mockedFichierUtilitaire.when(() -> FichierUtilitaire.lireTokenSecurise(context))
                .thenReturn("TOKEN_EXISTANT");

        portailConnexionApi.recupererLogo("http://url", mockLogoListener);

        // Vérifie que l'appel part avec le bon token
        verify(mockApi).executeRequestJsonObject(
                eq("http://url"),
                eq("TOKEN_EXISTANT"),
                org.mockito.ArgumentMatchers.contains("documents/download"),
                any()
        );
    }

    @Test
    public void recupererLogo_TokenAbsent_RetourneErreur() {
        // On simule l'absence de token
        mockedFichierUtilitaire.when(() -> FichierUtilitaire.lireTokenSecurise(context))
                .thenReturn(null);

        portailConnexionApi.recupererLogo("http://url", mockLogoListener);

        verify(mockLogoListener).onErreur("Pas de token disponible");
        // Vérifie qu'aucune requête n'est partie
        verify(mockApi, never()).executeRequestJsonObject(anyString(), anyString(), anyString(), any());
    }

    /**
     * Teste le cas SUCCESS : Le JSON arrive, on le décode et on renvoie un Bitmap.
     */
    @Test
    public void recupererLogo_ReponseJsonValide_DecodeEtRenvoieBitmap() {
        // 1. Préparation des données simulées
        String fakeBase64 = "SGVsbG8="; // Simule du contenu image encodé
        byte[] fakeBytes = new byte[]{1, 2, 3}; // Simule les octets décodés
        Bitmap mockBitmap = mock(Bitmap.class); // Simule l'image finale

        // 2. On apprend aux mocks Android comment se comporter
        // Quand on appelle Base64.decode, retourne nos fakeBytes
        mockedBase64.when(() -> Base64.decode(eq(fakeBase64), anyInt()))
                .thenReturn(fakeBytes);

        // Quand on appelle BitmapFactory avec nos fakeBytes, retourne le mockBitmap
        mockedBitmapFactory.when(() -> BitmapFactory.decodeByteArray(eq(fakeBytes), anyInt(), anyInt()))
                .thenReturn(mockBitmap);

        // On simule qu'un token existe
        mockedFichierUtilitaire.when(() -> FichierUtilitaire.lireTokenSecurise(context))
                .thenReturn("TOKEN");

        // 3. Appel de la méthode
        portailConnexionApi.recupererLogo("http://url", mockLogoListener);

        // 4. Capture du callback API
        ArgumentCaptor<Api.ApiJsonListener> captor = ArgumentCaptor.forClass(Api.ApiJsonListener.class);
        verify(mockApi).executeRequestJsonObject(anyString(), anyString(), anyString(), captor.capture());

        // 5. Simulation de la réponse JSON du serveur
        JSONObject jsonResponse = new JSONObject();
        try {
            jsonResponse.put("content", fakeBase64); // Le serveur renvoie le contenu
            captor.getValue().onSuccess(jsonResponse); // On déclenche le succès
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 6. Vérification
        // On vérifie que le Listener a bien reçu notre Bitmap simulé
        verify(mockLogoListener).onLogoRecu(mockBitmap);
    }

    /**
     * Teste le cas où le JSON est valide mais ne contient pas l'image.
     */
    @Test
    public void recupererLogo_ReponseSansContent_RenvoieErreur() {
        mockedFichierUtilitaire.when(() -> FichierUtilitaire.lireTokenSecurise(context)).thenReturn("TOKEN");

        portailConnexionApi.recupererLogo("http://url", mockLogoListener);

        ArgumentCaptor<Api.ApiJsonListener> captor = ArgumentCaptor.forClass(Api.ApiJsonListener.class);
        verify(mockApi).executeRequestJsonObject(anyString(), anyString(), anyString(), captor.capture());

        // JSON vide sans la clé "content"
        JSONObject jsonVide = new JSONObject();
        captor.getValue().onSuccess(jsonVide);

        verify(mockLogoListener).onErreur(org.mockito.ArgumentMatchers.contains("Pas de contenu"));
    }

    /**
     * Teste le cas d'erreur 404 (Fichier introuvable).
     * Ton code a une logique spéciale pour transformer le message.
     */
    @Test
    public void recupererLogo_Erreur404_MessageSpecifique() {
        mockedFichierUtilitaire.when(() -> FichierUtilitaire.lireTokenSecurise(context)).thenReturn("TOKEN");

        portailConnexionApi.recupererLogo("http://url", mockLogoListener);

        ArgumentCaptor<Api.ApiJsonListener> captor = ArgumentCaptor.forClass(Api.ApiJsonListener.class);
        verify(mockApi).executeRequestJsonObject(anyString(), anyString(), anyString(), captor.capture());

        // Simulation erreur 404 venant de l'API
        captor.getValue().onError("Erreur réseau : 404 Not Found");

        // Vérifie que le message a été traduit pour l'utilisateur
        verify(mockLogoListener).onErreur(org.mockito.ArgumentMatchers.contains("Logo 'logo.png' introuvable"));
    }

    /**
     * Teste le cas d'erreur standard (Autre que 404).
     */
    @Test
    public void recupererLogo_AutreErreur_MessageStandard() {
        mockedFichierUtilitaire.when(() -> FichierUtilitaire.lireTokenSecurise(context)).thenReturn("TOKEN");

        portailConnexionApi.recupererLogo("http://url", mockLogoListener);

        ArgumentCaptor<Api.ApiJsonListener> captor = ArgumentCaptor.forClass(Api.ApiJsonListener.class);
        verify(mockApi).executeRequestJsonObject(anyString(), anyString(), anyString(), captor.capture());

        captor.getValue().onError("Timeout");

        verify(mockLogoListener).onErreur(org.mockito.ArgumentMatchers.contains("Erreur téléchargement logo : Timeout"));
    }
}