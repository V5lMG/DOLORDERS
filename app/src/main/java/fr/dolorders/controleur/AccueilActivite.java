/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * AccueilActivite.java
 */
package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import fr.dolorders.R;
import fr.dolorders.modele.service.ReseauService;

/**
 * Activité d'accueil.
 * Affiche les actions principales et
 * reflète les états de connexion réseau
 * et de synchronisation en temps réel.
 *
 * @author Valentin Munier-Génie
 */
public class AccueilActivite extends BaseActivite {

    /**
     * Champ affichant le statut de connexion (connecté / hors ligne).
     */
    private TextView texteStatutConnexion;

    /**
     * Service de surveillance réseau (mise à jour UI via callbacks).
     */
    private final ReseauService reseauService = new ReseauService();

    /**
     * Retourne le layout de contenu spécifique à l'écran d'accueil.
     *
     * @return resId du layout d'accueil
     */
    @Override
    protected int getLayoutContenu() { return R.layout.accueil; }

    @Override
    protected int getNumeroPageAide() {
        return 1;
    }

    /**
     * Initialise l'écran et applique l'état réseau courant.
     *
     * @param savedInstanceState état sauvegardé (si présent)
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(0, 0, false);

        binderVuesAccueil();
        appliquerStatutConnexion(reseauService.estConnecte());
    }

    /**
     * Démarre la surveillance réseau et met à jour
     * l'UI lors des changements de connectivité.
     */
    @Override
    protected void onStart() {
        super.onStart();

        reseauService.demarrerSurveillance(
                this,
                widgetIconeStatutWifi,
                new ReseauService.RappelReseau() {
                    @Override
                    public void onConnecte() {
                        appliquerStatutConnexion(true);
                    }

                    @Override
                    public void onDeconnecte() {
                        appliquerStatutConnexion(false);
                    }
                }
        );
    }

    /**
     * Arrête la surveillance réseau pour éviter
     * les fuites et callbacks hors cycle de vie.
     */
    @Override
    protected void onStop() {
        super.onStop();
        reseauService.arreterSurveillance(this);
    }

    /**
     * Lie les vues de l'écran d'accueil.
     */
    private void binderVuesAccueil() {
        texteStatutConnexion = findViewById(R.id.texte_statut_connexion);
    }

    /**
     * Met à jour le texte et la couleur du statut de connexion.
     *
     * @param connecte true si internet est disponible et validé, false sinon
     */
    private void appliquerStatutConnexion(boolean connecte) {

        if (texteStatutConnexion != null) {
            if (connecte) {
                texteStatutConnexion.setText(R.string.acc_connexion_ok);
                texteStatutConnexion.setTextColor(getColor(R.color.vert));
            } else {
                texteStatutConnexion.setText(R.string.acc_connexion_ko);
                texteStatutConnexion.setTextColor(getColor(R.color.rouge));
            }
        }
    }

    /**
     * Clic sur le bouton "Clients" (Liste).
     * XML: android:onClick="onClickListeClients"
     */
    public void onClickListeClients(View v) {
        startActivity(new Intent(this, ClientActivite.class));
    }

    /**
     * Clic sur le bouton "Commandes" (Liste).
     * XML: android:onClick="onClickListeCommandes"
     */
    public void onClickListeCommandes(View v) {
        startActivity(new Intent(this, CommandeActivite.class));
    }

    /**
     * Clic sur le bouton "Créer un client" (Ajout).
     * XML: android:onClick="onClickCreerClient"
     */
    public void onClickCreerClient(View v) {
        startActivity(new Intent(this, CreerClientActivite.class));
    }

    /**
     * Clic sur le bouton "Créer une commande" (Ajout).
     * XML: android:onClick="onClickCreerCommande"
     */
    public void onClickCreerCommande(View v) {
        Toast.makeText(this, "Incoming Soon", Toast.LENGTH_SHORT).show();
    }

    /**
     * Clic sur le bouton "Envoyer les données".
     * XML: android:onClick="onClickEnvoyerDonnees"
     */
    public void onClickEnvoyerDonnees(View v) {
        Toast.makeText(this, "Incoming Soon", Toast.LENGTH_SHORT).show();
    }

    /**
     * Clic sur le bouton "Recharger les données".
     * XML: android:onClick="onClickRechargerDonnees"
     */
    public void onClickRechargerDonnees(View v) {
        Toast.makeText(this, "Incoming Soon", Toast.LENGTH_SHORT).show();
    }
}