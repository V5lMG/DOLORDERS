/*
 * Pas de copyright ni de droit d'auteur           31/01/2026
 * ClientServiceTest.java
 */
package fr.dolorders.modele.service;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.json.JSONException;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.stockage.ClientStockage;

/**
 * Tests unitaires purs (JVM) pour ClientService.
 * Objectifs :
 * 1. Vérifier la validation des champs obligatoires.
 * 2. Vérifier la logique de détection de doublons.
 * 3. Vérifier la gestion des erreurs techniques (Exceptions).
 */
public class ClientServiceTest {

    @Mock
    private Context context;

    @Mock
    private ClientStockage clientStockage;

    @Mock
    private Client client;

    private ClientService clientService;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // Instanciation du service
        clientService = new ClientService(context);

        // Injection du mock ClientStockage via Réflexion
        // (Permet de remplacer l'instance créée avec "new" dans le constructeur)
        Field field = ClientService.class.getDeclaredField("clientStockage");
        field.setAccessible(true);
        field.set(clientService, clientStockage);

        // Configuration par défaut d'un client valide pour les tests nominaux
        configurerClientValide();
    }

    @Test
    public void traiterCreation_Erreur_SiNomVide() throws JSONException, IOException {
        when(client.getNom()).thenReturn(""); // Cas erreur

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_NOM_OBLIGATOIRE, resultat);
        // On vérifie qu'on n'a JAMAIS tenté de sauvegarder
        verify(clientStockage, never()).clientExisteDeja(any());
    }

    @Test
    public void traiterCreation_Erreur_SiAdresseVide() {
        when(client.getAdresse()).thenReturn(null);

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_ADRESSE_OBLIGATOIRE, resultat);
    }

    @Test
    public void traiterCreation_Erreur_SiVilleVide() {
        when(client.getVille()).thenReturn("   "); // Espace seul = vide

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_VILLE_OBLIGATOIRE, resultat);
    }

    @Test
    public void traiterCreation_Erreur_SiCodePostalVide() {
        when(client.getCodePostal()).thenReturn("");

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_CP_OBLIGATOIRE, resultat);
    }

    @Test
    public void traiterCreation_Erreur_SiCodePostalFormatInvalide() {
        // Code postal à 3 chiffres au lieu de 5
        when(client.getCodePostal()).thenReturn("123");

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_CP_FORMAT, resultat);
    }

    @Test
    public void traiterCreation_Erreur_SiTelephoneInvalide() {
        // Le service délègue la validation au modèle Client.
        // On simule que le modèle Client renvoie une erreur.
        when(client.validerTelephone()).thenReturn("FORMAT_INVALIDE");

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.PREFIXE_TEL + "FORMAT_INVALIDE", resultat);
    }

    @Test
    public void traiterCreation_Erreur_SiEmailInvalide() {
        when(client.validerEmail()).thenReturn("FORMAT_MAIL_HS");

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.PREFIXE_MAIL + "FORMAT_MAIL_HS", resultat);
    }

    @Test
    public void traiterCreation_Erreur_SiClientExisteDeja() throws Exception {
        // Le client est valide, mais le stockage dit qu'il existe déjà
        when(clientStockage.clientExisteDeja(client)).thenReturn(true);

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_CLIENT_EXISTE, resultat);
        // On ne doit PAS l'ajouter
        verify(clientStockage, never()).ajouterDansLocal(any());
    }

    @Test
    public void traiterCreation_Succes_SiNouveauClient() throws Exception {
        // Cas nominal : Client valide et n'existe pas
        when(clientStockage.clientExisteDeja(client)).thenReturn(false);

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_OK, resultat);
        // Vérification : L'ajout a bien été déclenché
        verify(clientStockage).ajouterDansLocal(client);

        // Vérification : Les champs techniques ont été initialisés
        verify(client).setFkUserSaisie("TOTO");
        verify(client).setMajEffectue(0);
    }

    @Test
    public void traiterCreation_ErreurTechnique_SiExceptionStockage() throws Exception {
        when(clientStockage.clientExisteDeja(client)).thenReturn(false);

        // Simulation d'une erreur d'écriture (ex: disque plein ou JSON corrompu)
        doThrow(new IOException("Disque plein")).when(clientStockage).ajouterDansLocal(client);

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_ERREUR_TECHNIQUE, resultat);
    }

    @Test
    public void traiterCreation_ErreurTechnique_SiExceptionJson() throws Exception {
        // Simulation erreur JSON lors de la lecture
        when(clientStockage.clientExisteDeja(client)).thenThrow(new JSONException("Format incorrect"));

        String resultat = clientService.traiterCreationClient(client);

        assertEquals(ClientService.RETOUR_ERREUR_TECHNIQUE, resultat);
    }

    /**
     * Configure le mock "client" pour qu'il passe toutes les validations par défaut.
     * Cela permet de tester uniquement ce qui nous intéresse dans chaque test
     * en surchargeant une seule valeur.
     */
    private void configurerClientValide() {
        when(client.getNom()).thenReturn("Dupont");
        when(client.getAdresse()).thenReturn("10 Rue de la Paix");
        when(client.getVille()).thenReturn("Paris");
        when(client.getCodePostal()).thenReturn("75000");

        // Validation déléguée : null signifie "Pas d'erreur"
        when(client.validerTelephone()).thenReturn(null);
        when(client.validerEmail()).thenReturn(null);
    }
}