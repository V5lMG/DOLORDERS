/*
 * Pas de copyright ni de droit d'auteur      04/12/2025
 * ClientFormActivity.java
 */
package fr.dolorders.controller;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import fr.dolorders.model.Client;

/**
 * ClientFormActivity est l'activité responsable de l'affichage et de la gestion
 * du formulaire client dans l'application DolOrders.
 * <p>
 * Cette activité sert de contrôleur pour l'écran de création ou de modification
 * d'un client.
 * </p>
 *
 * <p>Responsabilités principales :</p>
 * <ul>
 *     <li>Afficher le formulaire de saisie pour un client</li>
 *     <li>Récupérer les données saisies par l'utilisateur</li>
 *     <li>Créer ou mettre à jour un objet {@link Client} avec les informations du formulaire</li>
 *     <li>Appeler le contrôleur ou l'API pour sauvegarder les données côté serveur ou localement</li>
 *     <li>Gérer les validations et notifications d'erreurs</li>
 * </ul>
 *
 * @author TODO
 */
public class ClientFormActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // TODO : Initialiser les champs, boutons et logique de formulaire
    }
    // TODO : Ajouter méthodes pour valider le formulaire, récupérer les données et les envoyer au modèle
}