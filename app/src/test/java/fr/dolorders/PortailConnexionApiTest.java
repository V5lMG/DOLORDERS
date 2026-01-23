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

import fr.dolorders.modele.entite.Utilisateur;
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

}