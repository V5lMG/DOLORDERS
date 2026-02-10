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
import fr.dolorders.modele.service.NotificationService;
import fr.dolorders.modele.service.ReseauService;
import fr.dolorders.modele.service.TelechargementService;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.SessionStockage;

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

    private TelechargementService telechargementService;

    private NotificationService notificationService;

    /**
     * Retourne le layout de contenu spécifique à l'écran d'accueil.
     *
     * @return resId du layout d'accueil
     */
    @Override
    protected int getLayoutContenu() { return R.layout.accueil; }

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

        ClientStockage clientStockage = new ClientStockage(this, "clients_local.json", "clients_importe.json");
        ArticleStockage articleStockage = new ArticleStockage(this);
        SessionStockage stockageSession = new SessionStockage(this);
        telechargementService = new TelechargementService(this, clientStockage, articleStockage, stockageSession);
        notificationService = new NotificationService(this);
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
                widgetIconeStatutWifi, // si ton header l’affiche sur cette page (sinon null)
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
     * Clic sur le bouton "Créer une commande" (Ajout).
     * XML: android:onClick="onClickCreerCommande"
     */
    public void onClickCreerCommande(View v) {
        startActivity(new Intent(this, RechercheClientActivite.class));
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
     * Clic sur le bouton "Envoyer les données".
     * XML: android:onClick="onClickEnvoyerDonnees"
     */
    public void onClickEnvoyerDonnees(View v) {
        Toast.makeText(this, "Incoming Soon", Toast.LENGTH_SHORT).show();
    }

    /**
     * Action déclenchée par le clic sur le bouton "Recharger Données".
     * <p>
     * Orchestre le flux de synchronisation :
     * <ol>
     * <li>Vérifie les pré-requis réseaux (Fail-fast).</li>
     * <li>Verrouille l'interface pour empêcher les actions concurrentes.</li>
     * <li>Délègue le traitement lourd au service asynchrone.</li>
     * </ol>
     * </p>
     *
     * @param v La vue (bouton) à l'origine de l'événement.
     */
    public void onClickRechargerDonnees(View v) {

        if (!reseauService.estConnecte()) {
            notificationService.afficherMessageErreur(
                    getString(R.string.tel_msg_erreur_internet_titre),
                    getString(R.string.tel_msg_erreur_internet)
            );
            return;
        }

        notificationService.afficherPopUpGeneral(
            getString(R.string.tel_dialog_titre_confirm),
            getString(R.string.tel_dialog_question),
            false,
            () -> { // Exécuté seulement après clic sur OUI

                v.setEnabled(false);

                notificationService.demarrerMultiSynchronisation(() -> {
                    v.setEnabled(true);
                });

                // Lancement Sync Clients
                telechargementService.synchroniserClients(
                    msgSucces -> {
                        notificationService.setClientsTermine(true, msgSucces);
                    },
                    msgErreur -> {
                        String messageClair = !reseauService.estConnecte()
                                ? getString(R.string.tel_msg_erreur_connexion)
                                : getString(R.string.tel_msg_erreur_serveur);
                        notificationService.setClientsTermine(false, messageClair);
                    }
                );

                // Lancement Sync Articles
                telechargementService.synchroniserArticles(
                    msgSucces -> {
                        notificationService.setArticlesTermine(true, msgSucces);
                    },
                    msgErreur -> {
                        String messageClair = !reseauService.estConnecte()
                                ? getString(R.string.tel_msg_erreur_connexion)
                                : getString(R.string.tel_msg_erreur_serveur);
                        notificationService.setArticlesTermine(false, messageClair);
                    }
                );
            }
        );
    }
}
