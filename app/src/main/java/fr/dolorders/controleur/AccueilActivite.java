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
import androidx.activity.result.contract.ActivityResultContracts;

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
import fr.dolorders.modele.service.ResumeCommandeService;
import fr.dolorders.modele.service.TelechargementService;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.SessionStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Activite d'accueil de l'application.
 * Gere la navigation principale et la synchronisation des donnees.
 *
 * @author Valentin Munier-Génie
 * @author Rodrigo Xavier Taborda
 * @author Erwan Thierry
 */
public class AccueilActivite extends BaseActivite {

    private TextView texteStatutConnexion;
    private final ReseauService reseauService = new ReseauService();
    private ClientService clientService;
    private CommandeService commandeService;
    private TelechargementService telechargementService;
    private NotificationService notificationService;
    private SessionStockage sessionStockage;

    /**
     * Fournit l'identifiant du layout pour cette activite.
     *
     * @return L'identifiant de la ressource layout
     */
    @Override
    protected int getLayoutContenu() {
        return R.layout.accueil;
    }

    /**
     * Initialise l'activite et ses differents services.
     *
     * @param savedInstanceState Etat sauvegarde de l'instance
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(0, 0, false);
        binderVuesAccueil();

        ClientStockage clientStockage = new ClientStockage(
                this,
                "clients_local.json",
                "clients_importe.json"
        );
        ArticleStockage articleStockage = new ArticleStockage(this);
        SessionStockage stockageSession = new SessionStockage(this);

        telechargementService = new TelechargementService(
                this,
                clientStockage,
                articleStockage,
                stockageSession
        );
        notificationService = new NotificationService(this);
        clientService = new ClientService(this);
        commandeService = new CommandeService(this);
        sessionStockage = new SessionStockage(this);

        appliquerDerniereSynchro();
        appliquerStatutConnexion(reseauService.estConnecte());
    }

    /**
     * Demarre l'ecoute de l'etat du reseau au lancement.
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
        appliquerStatutConnexion(reseauService.estConnecte());
    }

    /**
     * Met a jour les compteurs de donnees a la reprise.
     */
    @Override
    protected void onResume() {
        super.onResume();
        appliquerElementEnAttente();
    }

    /**
     * Arrete l'ecoute du reseau lors de l'arret de l'activite.
     */
    @Override
    protected void onStop() {
        super.onStop();
        reseauService.arreterSurveillance();
    }

    /**
     * Associe les elements de l'interface graphique aux variables.
     */
    private void binderVuesAccueil() {
        texteStatutConnexion = findViewById(R.id.texte_statut_connexion);
    }

    /**
     * Change l'affichage du statut selon l'etat de la connexion.
     *
     * @param connecte Vrai si l'appareil est connecte a internet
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
     * Affiche le nombre d'elements locaux en attente de televersement.
     */
    private void appliquerElementEnAttente() {
        List<Client> clients = clientService.recupererTousLesClientsLocaux();
        List<Commande> cmds = commandeService.recupererToutesLesCommandesLocales();

        int nbClients = (clients != null) ? clients.size() : 0;
        int nbCommandes = (cmds != null) ? cmds.size() : 0;
        int total = nbClients + nbCommandes;

        TextView texteTotal = findViewById(R.id.texte_elements_en_attente);
        if (texteTotal != null) {
            if (total > 0) {
                texteTotal.setText(String.valueOf(total));
            } else {
                texteTotal.setText(
                        R.string.acc_valeur_defaut_pour_donnee_en_attente
                );
            }
        }
    }

    /**
     * Affiche la date et l'heure de la derniere synchronisation reussie.
     */
    private void appliquerDerniereSynchro() {
        String synchro = sessionStockage.recupererDateSynchronisation();
        TextView texteDateSynchro = findViewById(R.id.texte_derniere_synchro);

        if (texteDateSynchro != null && synchro != null && !synchro.isEmpty()) {
            texteDateSynchro.setText(synchro);
        }
    }

    /**
     * Ouvre l'ecran de la liste des clients.
     *
     * @param v La vue ayant declenche l'action
     */
    public void onClickListeClients(View v) {
        startActivity(new Intent(this, ClientActivite.class));
    }

    /**
     * Ouvre l'ecran de recherche de client pour creer une commande.
     *
     * @param v La vue ayant declenche l'action
     */
    public void onClickCreerCommande(View v) {
        startActivity(new Intent(this, RechercheClientActivite.class));
    }

    /**
     * Ouvre l'ecran de l'historique des commandes.
     *
     * @param v La vue ayant declenche l'action
     */
    public void onClickListeCommandes(View v) {
        startActivity(new Intent(this, CommandeActivite.class));
    }

    /**
     * Lance l'activite de creation d'un nouveau client.
     *
     * @param v La vue ayant declenche l'action
     */
    public void onClickCreerClient(View v) {
        Intent intent = new Intent(this, CreerClientActivite.class);
        lanceurCreationClient.launch(intent);
    }

    private final ActivityResultLauncher<Intent> lanceurCreationClient =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        boolean estOk = result.getResultCode()
                                == android.app.Activity.RESULT_OK;
                        if (estOk && result.getData() != null) {
                            Client nouveauClient = (Client) result.getData()
                                    .getSerializableExtra("nouveau_client");
                            if (nouveauClient != null) {
                                proposerCreationCommande(nouveauClient);
                            }
                        }
                    }
            );

    /**
     * Demande a l'utilisateur de creer une commande pour le client ajoute.
     *
     * @param client Le client fraichement cree
     */
    private void proposerCreationCommande(Client client) {
        String msg = getString(
                R.string.acc_dialog_nouveau_client_msg,
                client.getNom()
        );

        notificationService.afficherPopUpClientCree(
                getString(R.string.dialog_nouveau_client_titre),
                msg,
                () -> {
                    ResumeCommandeService.reinitialiserCommande();
                    Intent intent = new Intent(this, ChoixArticleActivite.class);
                    intent.putExtra("client_selectionne", client);
                    startActivity(intent);
                }
        );
    }

    /**
     * Gere le televersement des donnees locales vers le serveur distant.
     *
     * @param v La vue ayant declenche l'action
     */
    public void onClickEnvoyerDonnees(View v) {
        if (!reseauService.estConnecte()) {
            notificationService.afficherPopupErreurInternet();
        } else {
            preparerEnvoiDonnees();
        }
    }

    /**
     * Prepare et verifie les donnees avant l'envoi vers le serveur.
     */
    private void preparerEnvoiDonnees() {
        List<Client> clients = clientService.recupererTousLesClientsLocaux();
        List<Commande> cmds = commandeService.recupererToutesLesCommandesLocales();

        if (clients.isEmpty() && cmds.isEmpty()) {
            Toast.makeText(
                    this,
                    R.string.msg_aucune_donnee_televerser,
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            confirmerEnvoiDonnees(clients, cmds);
        }
    }

    /**
     * Affiche la boite de confirmation avant l'envoi.
     * * @param clients Liste des clients a envoyer
     * @param cmds Liste des commandes a envoyer
     */
    private void confirmerEnvoiDonnees(List<Client> clients, List<Commande> cmds) {
        String msg = getString(
                R.string.acc_dialog_confirm_envoi_msg,
                clients.size(),
                cmds.size()
        );
        String titre = getString(R.string.acc_dialog_confirm_envoi_titre);

        notificationService.afficherPopUpGeneral(titre, msg, () -> {
            if (!clients.isEmpty()) {
                executerProcessusTeleversementClient(clients, cmds);
            } else {
                executerProcessusTeleversementCommandes(cmds, new ArrayList<>());
            }
        });
    }

    /**
     * Verifie la connexion et lance la demande de synchronisation.
     *
     * @param v La vue ayant declenche l'action
     */
    public void onClickRechargerDonnees(View v) {
        if (!reseauService.estConnecte()) {
            notificationService.afficherPopupErreurInternet();
        } else {
            demanderConfirmationRechargement(v);
        }
    }

    /**
     * Lance le processus de synchronisation depuis un element de menu.
     */
    public void lancerMultiSynchronisationDepuisMenu() {
        View bouton = findViewById(R.id.nav_synchro_donnees);
        demanderConfirmationRechargement(bouton);
    }

    /**
     * Affiche une popup de confirmation avant d'ecraser les donnees locales.
     *
     * @param bouton Le bouton a desactiver temporairement
     */
    private void demanderConfirmationRechargement(View bouton) {
        notificationService.afficherPopUpGeneral(
                getString(R.string.tel_dialog_titre_confirm),
                getString(R.string.tel_dialog_question),
                () -> lancerMultiSynchronisation(bouton)
        );
    }

    /**
     * Initie la recuperation des clients et des articles depuis le serveur.
     *
     * @param bouton Le bouton a desactiver durant le chargement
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
                    String msgErreur = genererMessageErreurClair(err);
                    notificationService.setClientsTermine(false, msgErreur);
                    synchroniserFluxArticles();
                }
        );

        notificationService.afficherPopUpChargement(
                () -> gererFinMultiSynchronisation(bouton)
        );
    }

    /**
     * Finalise l'interface visuelle une fois la recuperation distante achevee.
     *
     * @param bouton Le bouton a reactiver
     */
    private void gererFinMultiSynchronisation(View bouton) {
        if (bouton != null) bouton.setEnabled(true);

        boolean clientsOk = notificationService.isClientsSucces();
        boolean articlesOk = notificationService.isArticlesSucces();

        if (clientsOk && articlesOk) {
            String dateActuelle = DateUtilitaire.getMaintenantDate();
            String formater = DateUtilitaire.formaterDatePourAffichage(dateActuelle);
            sessionStockage.enregistrerDateSynchronisation(formater);
            Toast.makeText(
                    this,
                    R.string.msg_synchro_reussie,
                    Toast.LENGTH_SHORT
            ).show();
        }

        appliquerElementEnAttente();
        appliquerDerniereSynchro();
    }

    /**
     * Declenche l'appel reseau pour rapatrier les articles.
     */
    private void synchroniserFluxArticles() {
        telechargementService.synchroniserArticles(
                msg -> notificationService.setArticlesTermine(true, msg),
                err -> {
                    String msgErreur = genererMessageErreurClair(err);
                    notificationService.setArticlesTermine(false, msgErreur);
                }
        );
    }

    /**
     * Determine le texte d'erreur a presenter en fonction de la connectivite.
     *
     * @param erreur L'erreur Volley recue
     * @return Le message formaté correspondant au probleme
     */
    private String genererMessageErreurClair(com.android.volley.VolleyError erreur) {
        if (erreur != null && erreur.getMessage() != null) {
            String msg = erreur.getMessage();
            if (msg.equals(getString(R.string.tel_msg_erreur_401_clients)) || 
                msg.equals(getString(R.string.tel_msg_erreur_403_clients)) ||
                msg.equals(getString(R.string.tel_msg_erreur_401_articles)) ||
                msg.equals(getString(R.string.tel_msg_erreur_403_articles))) {
                return msg;
            }
        }
        String message = getString(R.string.tel_msg_erreur_serveur);
        if (!reseauService.estConnecte()) {
            message = getString(R.string.tel_msg_erreur_connexion);
        }
        return message;
    }

    /**
     * Demarre l'envoi des nouveaux clients vers le serveur distant.
     *
     * @param aEnvoyer Liste des clients a televerser
     * @param commandesSuivantes Liste des commandes a traiter ensuite
     */
    private void executerProcessusTeleversementClient(
            List<Client> aEnvoyer,
            List<Commande> commandesSuivantes) {

        Object[] ui = notificationService
                .afficherProgressTeleversement(aEnvoyer.size());
        AlertDialog dialog = (AlertDialog) ui[0];
        ProgressBar bar = (ProgressBar) ui[1];
        ClientTeleversementService srv = new ClientTeleversementService(this);

        srv.lancerSynchronisation(aEnvoyer,
                new ClientTeleversementService.OnSyncListener() {
                    @Override
                    public void onProgress(int actuel, int total) {
                        runOnUiThread(() -> {
                            bar.setProgress(actuel);
                            String msg = getString(
                                    R.string.acc_envoi_clients_progress, actuel, total
                            );
                            dialog.setMessage(msg);
                        });
                    }

                    @Override
                    public void onTermine(List<String> erreurs) {
                        runOnUiThread(() -> gererFinTeleversementClient(
                                dialog, commandesSuivantes, erreurs
                        ));
                    }
                });
    }

    /**
     * Conclut l'envoi des clients et poursuit vers l'envoi des commandes.
     *
     * @param dialog La boite de dialogue de progression a fermer
     * @param commandes Liste des commandes restantes a envoyer
     * @param erreurs Liste des erreurs rencontrees
     */
    private void gererFinTeleversementClient(
            AlertDialog dialog,
            List<Commande> commandes,
            List<String> erreurs) {

        dialog.dismiss();
        if (commandes != null && !commandes.isEmpty()) {
            executerProcessusTeleversementCommandes(commandes, erreurs);
        } else {
            appliquerElementEnAttente();
            if (erreurs.isEmpty()) {
                Toast.makeText(
                        this,
                        R.string.msg_televersement_clients_reussi,
                        Toast.LENGTH_LONG
                ).show();
            } else {
                String msgErreur = String.join("\n", erreurs);
                String titre = getString(R.string.acc_erreur_synchro_clients_titre);
                notificationService.afficherMessageErreur(titre, msgErreur);
            }
        }
    }

    /**
     * Demarre l'envoi des commandes locales vers le serveur distant.
     *
     * @param aEnvoyer Liste des commandes a televerser
     * @param clientErreurs Erreurs provenant du televersement des clients
     */
    private void executerProcessusTeleversementCommandes(
            List<Commande> aEnvoyer,
            final List<String> clientErreurs) {

        Object[] ui = notificationService
                .afficherProgressTeleversement(aEnvoyer.size());
        AlertDialog dialog = (AlertDialog) ui[0];
        ProgressBar bar = (ProgressBar) ui[1];
        CommandeTeleversementService srv = new CommandeTeleversementService(this);

        srv.lancerSynchronisation(aEnvoyer,
                new CommandeTeleversementService.OnSyncListener() {
                    @Override
                    public void onProgress(int actuel, int total) {
                        runOnUiThread(() -> {
                            bar.setProgress(actuel);
                            String msg = getString(
                                    R.string.acc_envoi_commandes_progress, actuel, total
                            );
                            dialog.setMessage(msg);
                        });
                    }

                    @Override
                    public void onTermine(Map<Commande, String> commandeErreurs) {
                        runOnUiThread(() -> gererFinTeleversementCommandes(
                                dialog, clientErreurs, commandeErreurs
                        ));
                    }

                    @Override
                    public void onClientInexistant(Commande c, Runnable onComplete) {
                        runOnUiThread(() -> gererClientInexistant(dialog, c, onComplete));
                    }
                });
    }

    /**
     * Conclut l'envoi global des donnees et affiche le rapport d'erreurs.
     *
     * @param dialog La boite de dialogue de progression
     * @param clientErr Les eventuelles erreurs survenues pour les clients
     * @param cmdErr Les eventuelles erreurs survenues pour les commandes
     */
    private void gererFinTeleversementCommandes(
            AlertDialog dialog,
            List<String> clientErr,
            Map<Commande, String> cmdErr) {

        dialog.dismiss();
        appliquerElementEnAttente();

        boolean pasErreurClient = clientErr == null || clientErr.isEmpty();
        boolean pasErreurCommande = cmdErr == null || cmdErr.isEmpty();

        if (pasErreurClient && pasErreurCommande) {
            Toast.makeText(
                    this,
                    R.string.msg_televersement_commandes_reussi,
                    Toast.LENGTH_LONG
            ).show();
        } else {
            presenterRapportErreurs(clientErr, cmdErr);
        }
    }

    /**
     * Traite le cas ou une commande cible un client introuvable a distance.
     *
     * @param dialog La boite de dialogue de progression
     * @param commande La commande concernee
     * @param onComplete La suite de l'execution
     */
    private void gererClientInexistant(
            AlertDialog dialog,
            Commande commande,
            Runnable onComplete) {

        dialog.hide();
        String titre = getString(R.string.dialog_client_inexistant_titre);
        String intro = getString(
                R.string.dialog_client_inexistant_msg,
                commande.getNomClient()
        );

        notificationService.afficherPopUpListeCommandes(
                titre,
                intro,
                null,
                getString(R.string.btn_continuer),
                Collections.singletonList(commande),
                getString(R.string.acc_client_inexistant_detail),
                () -> {
                    commandeService.supprimerCommande(commande);
                    appliquerElementEnAttente();
                    dialog.show();
                    onComplete.run();
                }
        );
    }

    /**
     * Construit et soumet l'affichage des differents problemes rencontres.
     *
     * @param clientErreurs Les echecs lies aux clients
     * @param commandeErreurs Les echecs lies aux commandes
     */
    private void presenterRapportErreurs(
            List<String> clientErreurs,
            Map<Commande, String> commandeErreurs) {

        StringBuilder intro = new StringBuilder();
        String titre = getString(R.string.acc_erreur_synchro_generique_titre);

        if (clientErreurs != null && !clientErreurs.isEmpty()) {
            intro.append(getString(R.string.acc_erreur_synchro_intro));
            for(String erreur : clientErreurs) {
                intro.append("- ").append(erreur).append("\n");
            }
            intro.append("\n");
        }

        if (commandeErreurs != null && !commandeErreurs.isEmpty()) {
            afficherRapportCommandesEnErreur(titre, intro.toString(), commandeErreurs);
        } else if (clientErreurs != null && !clientErreurs.isEmpty()) {
            notificationService.afficherMessageErreur(titre, intro.toString());
        }
    }

    /**
     * Affiche une boite de dialogue contenant les commandes non envoyees.
     *
     * @param titre Le titre de la popup
     * @param intro L'introduction du message formaté
     * @param commandeErreurs La liste cle/valeur des erreurs par commande
     */
    private void afficherRapportCommandesEnErreur(
            String titre,
            String intro,
            Map<Commande, String> commandeErreurs) {

        String txt = intro + getString(R.string.acc_erreur_synchro_commandes_intro);

        List<Commande> cmdErreur = new ArrayList<>(commandeErreurs.keySet());
        String details = commandeErreurs.entrySet().stream()
                .map(e -> e.getKey().getNomClient() + ": " + e.getValue())
                .collect(Collectors.joining("\n"));

        notificationService.afficherPopUpListeCommandes(
             titre,
                txt,
                null,
                getString(R.string.btn_continuer),
                cmdErreur,
                details,
                () -> {
                    for (Commande c : cmdErreur) {
                        commandeService.supprimerCommande(c);
                    }
                    appliquerElementEnAttente();
                    Toast.makeText(
                            this,
                            R.string.acc_toast_commandes_erreur_supprimees,
                            Toast.LENGTH_SHORT
                    ).show();
                }
        );
    }
}