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
     * Gère le clic sur "Envoyer les données".
     */
    public void onClickEnvoyerDonnees(View v) {
        boolean estPret = verifierPreRequisEnvoi();

        if (estPret) {
            List<Client> clients = clientService.recupererTousLesClientsLocaux();
            confirmerEtLancerTeleversement(clients);
        }
    }

    /**
     * Gère le clic sur "Recharger Données".
     */
    public void onClickRechargerDonnees(View v) {
        if (!reseauService.estConnecte()) {
            notifierAbsenceInternet();
        } else {
            demanderConfirmationRechargement(v);
        }
    }

    /**
     * Vérifie si les conditions minimales sont réunies pour lancer un téléversement.
     * Contrôle la disponibilité de la connexion réseau et la présence de données en local.
     *
     * @return true si le réseau est disponible et qu'il y a des clients à envoyer, false sinon.
     */
    private boolean verifierPreRequisEnvoi() {
        boolean resultat = true;

        if (!reseauService.estConnecte()) {
            notificationService.afficherMessageErreur("Hors ligne", "Connexion internet requise.");
            resultat = false;
        } else if (clientService.recupererTousLesClientsLocaux().isEmpty()) {
            Toast.makeText(this, "Aucun client à téléverser.", Toast.LENGTH_SHORT).show();
            resultat = false;
        }

        return resultat;
    }

    /**
     * Affiche une boîte de dialogue de confirmation avant de lancer l'envoi des données.
     * Cette étape prévient l'utilisateur du volume de données qui va être synchronisé.
     *
     * @param aEnvoyer La liste des objets clients destinés au téléversement.
     */
    private void confirmerEtLancerTeleversement(List<Client> aEnvoyer) {
        String message = "Voulez-vous envoyer " + aEnvoyer.size() + " client(s) vers Dolibarr ?";

        notificationService.afficherPopUpGeneral("Confirmation d'envoi", message, false, () -> {
            executerProcessusTeleversement(aEnvoyer);
        });
    }

    /**
     * Initialise et lance le service de téléversement asynchrone.
     * Gère l'affichage de la barre de progression et les retours (succès/échec)
     * sur le thread UI via des callbacks dédiés.
     *
     * @param aEnvoyer La liste des clients à synchroniser avec Dolibarr.
     */
    private void executerProcessusTeleversement(List<Client> aEnvoyer) {
        Object[] ui = notificationService.afficherProgressTeleversement(aEnvoyer.size());
        AlertDialog progressDialog = (AlertDialog) ui[0];
        ProgressBar progressBar = (ProgressBar) ui[1];

        new ClientTeleversementService(this).lancerSynchronisation(aEnvoyer, new ClientTeleversementService.OnSyncListener() {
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
                    Toast.makeText(AccueilActivite.this, "Téléversement réussi !", Toast.LENGTH_LONG).show();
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

    /**
     * Affiche un message d'erreur standardisé lorsque l'utilisateur tente une action
     * nécessitant une connexion internet alors que l'appareil est hors ligne.
     */
    private void notifierAbsenceInternet() {
        notificationService.afficherMessageErreur(
                getString(R.string.tel_msg_erreur_internet_titre),
                getString(R.string.tel_msg_erreur_internet)
        );
    }

    /**
     * Affiche la pop-up de confirmation pour le rechargement complet des données.
     * En cas de validation, verrouille l'interface et lance la synchronisation descendante.
     *
     * @param bouton La vue (bouton) à désactiver pendant le
     *               traitement pour éviter les clics multiples.
     */
    private void demanderConfirmationRechargement(View bouton) {
        notificationService.afficherPopUpGeneral(
                getString(R.string.tel_dialog_titre_confirm),
                getString(R.string.tel_dialog_question),
                false,
                () -> lancerMultiSynchronisation(bouton)
        );
    }

    /**
     * Déclenche la synchronisation simultanée de tous les référentiels (Clients et Articles).
     * Désactive le bouton d'action et initialise le gestionnaire de statut de synchronisation globale.
     *
     * @param bouton Le bouton ayant déclenché l'action, à réactiver une fois terminé.
     */
    private void lancerMultiSynchronisation(View bouton) {
        bouton.setEnabled(false);

        notificationService.demarrerMultiSynchronisation(() -> bouton.setEnabled(true));

        synchroniserFluxClients();
        synchroniserFluxArticles();
    }

    /**
     * Gère spécifiquement le flux de téléchargement des clients depuis Dolibarr.
     * Met à jour l'interface de notification globale en fonction du résultat (succès ou erreur).
     */
    private void synchroniserFluxClients() {
        telechargementService.synchroniserClients(
                msg -> notificationService.setClientsTermine(true, msg),
                err -> notificationService.setClientsTermine(false, genererMessageErreurClair())
        );
    }

    /**
     * Gère spécifiquement le flux de téléchargement des articles depuis Dolibarr.
     * Met à jour l'interface de notification globale en fonction du résultat (succès ou erreur).
     */
    private void synchroniserFluxArticles() {
        telechargementService.synchroniserArticles(
                msg -> notificationService.setArticlesTermine(true, msg),
                err -> notificationService.setArticlesTermine(false, genererMessageErreurClair())
        );
    }

    /**
     * Analyse l'état de l'appareil pour fournir un message d'erreur utilisateur pertinent.
     * Permet de distinguer une panne serveur d'une déconnexion réseau imprévue pendant le flux.
     *
     * @return Une chaîne de caractères localisée décrivant la cause probable de l'échec.
     */
    private String genererMessageErreurClair() {
        String message = getString(R.string.tel_msg_erreur_serveur);

        if (!reseauService.estConnecte()) {
            message = getString(R.string.tel_msg_erreur_connexion);
        }

        return message;
    }
}