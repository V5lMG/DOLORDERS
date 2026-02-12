/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * AccueilActivite.java
 */
package fr.dolorders.controleur;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;

import java.util.List;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.service.ClientService;
import fr.dolorders.modele.service.ClientTeleversementService;
import fr.dolorders.modele.service.CommandeService;
import fr.dolorders.modele.service.CommandeTeleversementService;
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

    /**
     * TODO
     */
    private ClientService clientService;

    /**
     * TODO
     */
    private CommandeService commandeService;

    /**
     * TODO
     */
    private TelechargementService telechargementService;

    /**
     * TODO
     */
    private NotificationService notificationService;

    /**
     * Retourne le layout de contenu spécifique à l'écran d'accueil.
     *
     * @return resId du layout d'accueil
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.accueil;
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

        ClientStockage clientStockage = new ClientStockage(this, "clients_local.json", "clients_importe.json");
        ArticleStockage articleStockage = new ArticleStockage(this);
        SessionStockage stockageSession = new SessionStockage(this);
        telechargementService = new TelechargementService(this, clientStockage, articleStockage, stockageSession);
        notificationService = new NotificationService(this);
        clientService = new ClientService(this);
        commandeService = new CommandeService(this);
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
        lanceurCreationClient.launch(new Intent(this, CreerClientActivite.class));
    }

    private final ActivityResultLauncher<Intent> lanceurCreationClient =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                            Client nouveauClient = (Client) result.getData().getSerializableExtra("nouveau_client");
                            if (nouveauClient != null) {
                                proposerCreationCommande(nouveauClient);
                            }
                        }
                    });

    private void proposerCreationCommande(Client client) {
        String message = "Voulez-vous créer une commande avec le client : " + client.getNom() + " ?";

        notificationService.afficherPopUpGeneral(
                "Nouveau client",
                message,
                false,
                () -> {
                    Intent intent = new Intent(this, ChoixArticleActivite.class);
                    intent.putExtra("client_selectionne", client);
                    startActivity(intent);
                }
        );
    }

    /**
     * Gère le clic sur "Envoyer les données".
     */
    public void onClickEnvoyerDonnees(View v) {
        if (!reseauService.estConnecte()) {
            notificationService.afficherMessageErreur("Hors ligne", "Connexion internet requise.");
            return;
        }

        List<Client> clients = clientService.recupererTousLesClientsLocaux();
        List<Commande> commandes = commandeService.recupererToutesLesCommandesLocales();

        if (clients.isEmpty() && commandes.isEmpty()) {
            Toast.makeText(this, "Aucune donnée à téléverser.", Toast.LENGTH_SHORT).show();
            return;
        }

        // On lance la confirmation globale
        String message = String.format("Voulez-vous envoyer %d client(s) et %d commande(s) ?", clients.size(), commandes.size());

        notificationService.afficherPopUpGeneral("Confirmation d'envoi", message, false, () -> {
            // ÉTAPE 1 : On lance d'abord les clients
            if (!clients.isEmpty()) {
                executerProcessusTeleversementClient(clients, commandes);
            } else {
                // S'il n'y a pas de clients, on passe directement aux commandes
                executerProcessusTeleversementCommandes(commandes);
            }
        });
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
//
//    /**
//     * Valide les pré-requis (réseau et données) avant
//     * de lancer l'envoi vers le serveur.
//     * @return true si l'envoi peut être initié.
//     */
//    private boolean verifierPreRequisEnvoi() {
//        boolean resultat = true;
//
//        if (!reseauService.estConnecte()) {
//            notificationService.afficherMessageErreur("Hors ligne", "Connexion internet requise.");
//            resultat = false;
//        }
//
//        else if (commandeService.recupererToutesLesCommandesLocales().isEmpty()) {
//            Toast.makeText(this, "Aucune commande à téléverser.", Toast.LENGTH_SHORT).show();
//            resultat = false;
//        }
//
//        return resultat;
//    }

//    /**
//     * Affiche une demande de confirmation pour les commandes.
//     * @param aEnvoyer Liste des commandes à synchroniser.
//     */
//    private void confirmerEtLancerTeleversementCommandes(List<Commande> aEnvoyer) {
//        String message = "Voulez-vous envoyer " + aEnvoyer.size() + " commande(s) vers Dolibarr ?";
//
//        notificationService.afficherPopUpGeneral("Confirmation d'envoi", message, false, () -> {
//            executerProcessusTeleversementCommandes(aEnvoyer);
//        });
//    }

    /**
     * Affiche une alerte informant l'utilisateur
     * qu'aucune connexion internet n'est détectée.
     */
    private void notifierAbsenceInternet() {
        notificationService.afficherMessageErreur(
                getString(R.string.tel_msg_erreur_internet_titre),
                getString(R.string.tel_msg_erreur_internet)
        );
    }

    /**
     * Demande confirmation à l'utilisateur avant de
     * vider et recharger les données locales.
     * @param bouton Bouton à verrouiller durant l'action.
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
     * Verrouille l'UI et déclenche la récupération
     * simultanée des clients et des articles.
     * @param bouton Vue à réactiver en fin de processus.
     */
    private void lancerMultiSynchronisation(View bouton) {
        bouton.setEnabled(false);

        notificationService.demarrerMultiSynchronisation(() -> bouton.setEnabled(true));

        synchroniserFluxClients();
        synchroniserFluxArticles();
    }

    /**
     * Déclenche la synchronisation descendante des
     * clients et met à jour l'interface de suivi.
     */
    private void synchroniserFluxClients() {
        telechargementService.synchroniserClients(
                msg -> notificationService.setClientsTermine(true, msg),
                err -> notificationService.setClientsTermine(false, genererMessageErreurClair())
        );
    }

    /**
     * Déclenche la synchronisation descendante des
     * articles et met à jour l'interface de suivi.
     */
    private void synchroniserFluxArticles() {
        telechargementService.synchroniserArticles(
                msg -> notificationService.setArticlesTermine(true, msg),
                err -> notificationService.setArticlesTermine(false, genererMessageErreurClair())
        );
    }

    /**
     * Produit un message d'erreur intelligible en
     * fonction de l'état du réseau et du serveur.
     * @return Le message d'erreur localisé.
     */
    private String genererMessageErreurClair() {
        String message = getString(R.string.tel_msg_erreur_serveur);

        if (!reseauService.estConnecte()) {
            message = getString(R.string.tel_msg_erreur_connexion);
        }

        return message;
    }

    /**
     * Initialise la barre de progression et lance
     * le service de synchronisation des clients.
     * @param aEnvoyer Données à transmettre à Dolibarr.
     */
    private void executerProcessusTeleversementClient(List<Client> aEnvoyer, List<Commande> commandesSuivantes) {
        Object[] ui = notificationService.afficherProgressTeleversement(aEnvoyer.size());
        AlertDialog progressDialog = (AlertDialog) ui[0];
        ProgressBar progressBar = (ProgressBar) ui[1];

        new ClientTeleversementService(this).lancerSynchronisation(aEnvoyer, new ClientTeleversementService.OnSyncListener() {
            @Override
            public void onProgress(int actuel, int total) {
                runOnUiThread(() -> {
                    progressBar.setProgress(actuel);
                    progressDialog.setMessage("Envoi Clients : " + actuel + " / " + total);
                });
            }

            @Override
            public void onTermine() {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    Log.d("SYNC", "✅ Clients terminés. Passage aux commandes...");
                    if (commandesSuivantes != null && !commandesSuivantes.isEmpty()) {
                        executerProcessusTeleversementCommandes(commandesSuivantes);
                    } else {
                        Toast.makeText(AccueilActivite.this, "Téléversement des clients réussi !", Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onErreur(String message) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    notificationService.afficherMessageErreur("Erreur synchronisation clients",
                            "L'envoi a échoué. Les commandes n'ont pas été envoyées par sécurité.\nDétail : " + message);
                });
            }
        });
    }

    /**
     * Initialise la barre de progression et lance
     * le service de synchronisation des commandes.
     * @param aEnvoyer Données à transmettre à Dolibarr.
     */
    private void executerProcessusTeleversementCommandes(List<Commande> aEnvoyer) {
        android.util.Log.d("SYNC_COMMANDES", "🚀 --- DÉBUT DU TÉLÉVERSEMENT ---");
        android.util.Log.d("SYNC_COMMANDES", "📦 Nombre de commandes à envoyer : " + aEnvoyer.size());

        Object[] ui = notificationService.afficherProgressTeleversement(aEnvoyer.size());
        AlertDialog progressDialog = (AlertDialog) ui[0];
        ProgressBar progressBar = (ProgressBar) ui[1];

        new CommandeTeleversementService(this).lancerSynchronisation(aEnvoyer, new CommandeTeleversementService.OnSyncListener() {
            @Override
            public void onProgress(int actuel, int total) {
                android.util.Log.i("SYNC_COMMANDES", "🔄 Progression : " + actuel + "/" + total);

                runOnUiThread(() -> {
                    progressBar.setProgress(actuel);
                    progressDialog.setMessage("Envoi commandes : " + actuel + " / " + total);
                });
            }

            @Override
            public void onTermine() {
                android.util.Log.i("SYNC_COMMANDES", "✅ --- TÉLÉVERSEMENT TERMINÉ AVEC SUCCÈS ---");

                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    Toast.makeText(AccueilActivite.this, "Téléversement des commandes réussi !", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onErreur(String message) {
                android.util.Log.e("SYNC_COMMANDES", "❌ --- ERREUR DE SYNCHRONISATION ---");
                android.util.Log.e("SYNC_COMMANDES", "📝 Message : " + message);

                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    notificationService.afficherMessageErreur("Erreur synchronisation commandes", message);
                });
            }
        });
    }
}