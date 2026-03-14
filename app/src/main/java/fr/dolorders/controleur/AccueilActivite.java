/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * AccueilActivite.java
 */
package fr.dolorders.controleur;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
import fr.dolorders.utilitaire.DateUtilitaire;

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
     * Service gérant la logique métier et
     * les opérations de persistance des clients.
     */
    private ClientService clientService;

    /**
     * Service gérant le cycle de vie des
     * commandes et les calculs associés.
     */
    private CommandeService commandeService;

    /**
     * Service responsable de la récupération
     * des données distantes (API) vers le stockage local.
     */
    private TelechargementService telechargementService;

    /**
     * Service centralisant la gestion des dialogues,
     * notifications et retours visuels utilisateur.
     */
    private NotificationService notificationService;

    /**
     * Stockage local de la session.
     */
    private SessionStockage sessionStockage;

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

        ClientStockage clientStockage = new ClientStockage(this, "clients_local.json", "clients_importe.json");
        ArticleStockage articleStockage = new ArticleStockage(this);
        SessionStockage stockageSession = new SessionStockage(this);
        telechargementService = new TelechargementService(this, clientStockage, articleStockage, stockageSession);
        notificationService = new NotificationService(this);
        clientService = new ClientService(this);
        commandeService = new CommandeService(this);
        sessionStockage = new SessionStockage(this);

        appliquerDerniereSynchro();
        appliquerElementEnAttente();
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
     * Récupère le nombre total d'éléments (clients + commandes) stockés localement
     * et met à jour l'indicateur visuel global de manière sécurisée.
     */
    private void appliquerElementEnAttente() {
        List<Client> clients = clientService.recupererTousLesClientsLocaux();
        List<Commande> commandes = commandeService.recupererToutesLesCommandesLocales();

        int nbClients = 0;
        int nbCommandes = 0;

        if (clients != null) {
            nbClients = clients.size();
        }

        if (commandes != null) {
            nbCommandes = commandes.size();
        }

        int total = nbClients + nbCommandes;

        TextView texteTotal = findViewById(R.id.texte_elements_en_attente);

        if (texteTotal != null) {
            if (total > 0) {
                texteTotal.setText(String.valueOf(total));
            } else {
                texteTotal.setText(R.string.acc_valeur_defaut_pour_donnee_en_attente);
            }
        }
    }

    /**
     * Récupère la date de la dernière synchronisation réussie depuis le stockage
     * et l'affiche dans le champ texte dédié.
     */
    private void appliquerDerniereSynchro() {
        String derniereSynchro = sessionStockage.recupererDateSynchronisation();
        TextView texteDateSynchro = findViewById(R.id.texte_derniere_synchro);

        if (texteDateSynchro != null) {
            if (derniereSynchro != null && !derniereSynchro.isEmpty()) {
                texteDateSynchro.setText(derniereSynchro);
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
        String message = getString(R.string.acc_dialog_nouveau_client_msg, client.getNom());

        notificationService.afficherPopUpClientCree(
                getString(R.string.dialog_nouveau_client_titre),
                message,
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
            notificationService.afficherMessageErreur(getString(R.string.acc_connexion_ko), getString(R.string.tel_msg_erreur_internet));
            return;
        }

        List<Client> clients = clientService.recupererTousLesClientsLocaux();
        List<Commande> commandes = commandeService.recupererToutesLesCommandesLocales();

        if (clients.isEmpty() && commandes.isEmpty()) {
            Toast.makeText(this, R.string.msg_aucune_donnee_televerser, Toast.LENGTH_SHORT).show();
            return;
        }

        String message = getString(R.string.acc_dialog_confirm_envoi_msg, clients.size(), commandes.size());

        notificationService.afficherPopUpGeneral(getString(R.string.acc_dialog_confirm_envoi_titre), message, false, () -> {
            if (!clients.isEmpty()) {
                executerProcessusTeleversementClient(clients, commandes);
            } else {
                executerProcessusTeleversementCommandes(commandes, new ArrayList<>());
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
     * Version sans paramètre pour appel externe (Toolbar/Menu)
     */
    public void lancerMultiSynchronisationDepuisMenu() {
        View bouton = findViewById(R.id.nav_synchro_donnees);
        demanderConfirmationRechargement(bouton);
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
    public void lancerMultiSynchronisation(View bouton) {
        if (bouton != null) bouton.setEnabled(false);

        notificationService.resetEtatsSynchronisation();

        telechargementService.synchroniserClients(
                msg -> {
                    notificationService.setClientsTermine(true, msg);
                    synchroniserFluxArticles();
                },
                err -> {
                    notificationService.setClientsTermine(false, genererMessageErreurClair());
                    synchroniserFluxArticles();
                }
        );

        notificationService.afficherPopUpChargement(
                getString(R.string.tel_dialog_titre),
                getString(R.string.tel_dialog_loading_clients),
                () -> {
                    if (bouton != null) bouton.setEnabled(true);

                    if (notificationService.isClientsSucces() && notificationService.isArticlesSucces()) {
                        String dateActuelle = DateUtilitaire.getMaintenantDate();
                        String dateFormater = DateUtilitaire.formaterDatePourAffichage(dateActuelle);
                        sessionStockage.enregistrerDateSynchronisation(dateFormater);
                        Toast.makeText(this, R.string.msg_synchro_reussie, Toast.LENGTH_SHORT).show();
                    }

                    appliquerElementEnAttente();
                    appliquerDerniereSynchro();
                }
        );
    }

    /**
     * Seconde étape : Synchronisation des articles.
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
                    progressDialog.setMessage(getString(R.string.acc_envoi_clients_progress, actuel, total));
                });
            }

            @Override
            public void onTermine(List<String> erreurs) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    if (commandesSuivantes != null && !commandesSuivantes.isEmpty()) {
                        executerProcessusTeleversementCommandes(commandesSuivantes, erreurs);
                    } else {
                        appliquerElementEnAttente();
                        if (erreurs.isEmpty()) {
                            Toast.makeText(AccueilActivite.this, R.string.msg_televersement_clients_reussi, Toast.LENGTH_LONG).show();
                        } else {
                            String messageErreur = String.join("\n", erreurs);
                            notificationService.afficherMessageErreur(getString(R.string.acc_erreur_synchro_clients_titre), messageErreur);
                        }
                    }
                });
            }
        });
    }

    /**
     * Initialise la barre de progression et lance
     * le service de synchronisation des commandes.
     * @param aEnvoyer Données à transmettre à Dolibarr.
     */
    private void executerProcessusTeleversementCommandes(List<Commande> aEnvoyer, final List<String> clientErreurs) {
        Object[] ui = notificationService.afficherProgressTeleversement(aEnvoyer.size());
        AlertDialog progressDialog = (AlertDialog) ui[0];
        ProgressBar progressBar = (ProgressBar) ui[1];

        new CommandeTeleversementService(this).lancerSynchronisation(aEnvoyer, new CommandeTeleversementService.OnSyncListener() {
            @Override
            public void onProgress(int actuel, int total) {
                runOnUiThread(() -> {
                    progressBar.setProgress(actuel);
                    progressDialog.setMessage(getString(R.string.acc_envoi_commandes_progress, actuel, total));
                });
            }

            @Override
            public void onTermine(Map<Commande, String> commandeErreurs) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    appliquerElementEnAttente();

                    boolean pasErreurClient = clientErreurs == null || clientErreurs.isEmpty();
                    boolean pasErreurCommande = commandeErreurs == null || commandeErreurs.isEmpty();

                    if (pasErreurClient && pasErreurCommande) {
                        Toast.makeText(AccueilActivite.this, R.string.msg_televersement_commandes_reussi, Toast.LENGTH_LONG).show();
                    } else {
                        presenterRapportErreurs(clientErreurs, commandeErreurs);
                    }
                });
            }

            @Override
            public void onClientInexistant(Commande commande, Runnable onComplete) {
                runOnUiThread(() -> {
                    progressDialog.hide();

                    String titre = getString(R.string.dialog_client_inexistant_titre);
                    String intro = getString(R.string.dialog_client_inexistant_msg, commande.getNomClient());

                    notificationService.afficherPopUpListeCommandes(
                            titre,
                            intro,
                            null,
                            getString(R.string.btn_continuer),
                            Collections.singletonList(commande),
                            "Ce client n'existe pas ou plus sur le serveur.",
                            () -> {
                                commandeService.supprimerCommande(commande);
                                appliquerElementEnAttente();
                                progressDialog.show();
                                onComplete.run();
                            }
                    );
                });
            }
        });
    }

    private void presenterRapportErreurs(List<String> clientErreurs, Map<Commande, String> commandeErreurs) {
        StringBuilder intro = new StringBuilder();
        String titre = getString(R.string.acc_erreur_synchro_generique_titre);

        if (clientErreurs != null && !clientErreurs.isEmpty()) {
            intro.append("Quelques clients n'ont pas pu être synchronisés :\n");
            for(String erreur : clientErreurs) {
                intro.append("- ").append(erreur).append("\n");
            }
            intro.append("\n");
        }

        if (commandeErreurs != null && !commandeErreurs.isEmpty()) {
            intro.append("Les commandes suivantes ont échoué et seront supprimées de votre appareil :");
            List<Commande> commandesEnErreur = new ArrayList<>(commandeErreurs.keySet());
            String detailsTechniques = commandeErreurs.entrySet().stream()
                    .map(e -> e.getKey().getNomClient() + ": " + e.getValue())
                    .collect(Collectors.joining("\n"));

            notificationService.afficherPopUpListeCommandes(
                    titre,
                    intro.toString(),
                    null,
                    getString(R.string.btn_continuer),
                    commandesEnErreur,
                    detailsTechniques,
                    () -> {
                        for (Commande c : commandesEnErreur) {
                            commandeService.supprimerCommande(c);
                        }
                        appliquerElementEnAttente();
                        Toast.makeText(this, "Les commandes en erreur ont été supprimées.", Toast.LENGTH_SHORT).show();
                    }
            );

        } else if (!clientErreurs.isEmpty()) {
            // Uniquement des erreurs client
            notificationService.afficherMessageErreur(titre, intro.toString());
        }
    }
}
