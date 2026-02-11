/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * AccueilActivite.java
 */
package fr.dolorders.controleur;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.service.ClientService;
import fr.dolorders.modele.service.ClientTeleversementService;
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

    private ClientService clientService;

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
        clientService = new ClientService(this);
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
     * Utilise la pop-up générale pour confirmation, puis lance le téléversement.
     */
    public void onClickEnvoyerDonnees(View v) {
        // 1. Vérification Fail-fast
        if (!reseauService.estConnecte()) {
            notificationService.afficherMessageErreur("Hors ligne", "Connexion internet requise.");
            return;
        }

        List<Client> aEnvoyer = clientService.recupererTousLesClientsLocaux();
        if (aEnvoyer.isEmpty()) {
            Toast.makeText(this, "Aucun client à téléverser.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 2. Utilisation de la méthode existante pour confirmation
        notificationService.afficherPopUpGeneral(
                "Confirmation d'envoi",
                "Voulez-vous envoyer " + aEnvoyer.size() + " client(s) vers Dolibarr ?",
                false, // Pas une erreur, juste une info
                () -> {
                    // --- CETTE ACTION S'EXÉCUTE SI L'UTILISATEUR CLIQUE SUR "OUI" ---

                    // 3. Affichage de la progression
                    Object[] ui = notificationService.afficherProgressTeleversement(aEnvoyer.size());
                    AlertDialog progressDialog = (AlertDialog) ui[0];
                    ProgressBar progressBar = (ProgressBar) ui[1];

                    // 4. Lancement du service métier
                    ClientTeleversementService teleService = new ClientTeleversementService(this);
                    teleService.lancerSynchronisation(aEnvoyer, new ClientTeleversementService.OnSyncListener() {
                        @Override
                        public void onProgress(int actuel, int total) {
                            runOnUiThread(() -> {
                                progressBar.setProgress(actuel);
                                progressDialog.setMessage("Envoi : " + actuel + " / " + total);
                            });
                        }

                        @Override
                        public void onTermine() {
                            runOnUiThread(() -> {
                                progressDialog.dismiss();
                                Toast.makeText(AccueilActivite.this, "vTéléversement réussi !", Toast.LENGTH_LONG).show();
                            });
                        }

                        @Override
                        public void onErreur(String message) {
                            runOnUiThread(() -> {
                                progressDialog.dismiss();
                                notificationService.afficherMessageErreur("Erreur synchronisation", message);
                            });
                        }
                    });
                }
        );
    }

    /**
     * Action déclenchée par le clic sur le bouton "Recharger Données".
     * Orchestre le flux de synchronisation :
     * Vérifie les pré-requis réseaux (Fail-fast).
     * Verrouille l'interface pour empêcher les actions concurrentes.
     * Délègue le traitement lourd au service asynchrone.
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
