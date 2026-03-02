/*
 * Pas de copyright ni de droit d'auteur           26/01/2026
 * AccueilActivite.java
 */
package fr.dolorders.controleur;

import static fr.dolorders.utilitaire.DateUtilitaire.formaterDatePourAffichage;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;

import java.util.List;
import java.util.Locale;

import fr.dolorders.R;
import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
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

        String message = "Voulez-vous envoyer " + clients.size() + " client(s) et "
                         + commandes.size() + " commande(s) ?";

        notificationService.afficherPopUpGeneral("Confirmation d'envoi", message, false, () -> {
            if (!clients.isEmpty()) {
                executerProcessusTeleversementClient(clients, commandes);
            } else {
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
        bouton.setEnabled(false);

        notificationService.resetEtatsSynchronisation();

        String dateActuelle = DateUtilitaire.getMaintenantDate();
        String dateFormater = DateUtilitaire.formaterDatePourAffichage(dateActuelle);

        notificationService.demarrerMultiSynchronisation(() -> {
            runOnUiThread(() -> {
                bouton.setEnabled(true);

                if (notificationService.isClientsSucces() && notificationService.isArticlesSucces()) {
                    sessionStockage.enregistrerDateSynchronisation(dateFormater);
                    appliquerDerniereSynchro();
                    Toast.makeText(this, "Synchronisation réussie !", Toast.LENGTH_SHORT).show();
                }
            });
        });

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
        Object[] ui = notificationService.afficherProgressTeleversement(aEnvoyer.size());
        AlertDialog progressDialog = (AlertDialog) ui[0];
        ProgressBar progressBar = (ProgressBar) ui[1];

        new CommandeTeleversementService(this).lancerSynchronisation(aEnvoyer, new CommandeTeleversementService.OnSyncListener() {
            @Override
            public void onProgress(int actuel, int total) {
                runOnUiThread(() -> {
                    progressBar.setProgress(actuel);
                    progressDialog.setMessage("Envoi commandes : " + actuel + " / " + total);
                });
            }

            @Override
            public void onTermine() {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    Toast.makeText(AccueilActivite.this, "Téléversement des commandes réussi !", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onErreur(Commande commande, String message, Runnable onIgnore) {
                runOnUiThread(() -> {
                    progressDialog.hide();

                    String titre;
                    String intro;

                    boolean estClientInexistant = message.contains("Code 404")
                            || message.contains("Code 500")
                            || message.toLowerCase().contains("socid")
                            || message.toLowerCase().contains("not found");

                    if (!reseauService.estConnecte()) {
                        titre = getString(R.string.dialog_erreur_connexion_titre);
                        intro = getString(R.string.dialog_erreur_connexion_msg);
                    } else if (estClientInexistant) {
                        titre = getString(R.string.dialog_client_inexistant_titre);
                        intro = getString(R.string.dialog_client_inexistant_msg, commande.getNomClient());
                    } else {
                        titre = "Erreur de synchronisation";
                        intro = "Une erreur serveur est survenue. La commande sera supprimée localement pour continuer.";
                    }

                    afficherPopupErreurForcee(commande, titre, intro, message, () -> {
                        if (onIgnore != null) {
                            progressDialog.show();
                            onIgnore.run();
                        } else {
                            commandeService.supprimerCommande(commande);
                            progressDialog.show();
                        }
                    });
                });
            }

            @Override
            public void onClientInexistant(Commande commande, Runnable onComplete) {
                onErreur(commande, "Code 404", onComplete);
            }
        });
    }

    /**
     * Affiche une popup stylisée avec les détails de la commande, un bouton unique et le code erreur caché.
     */
    private void afficherPopupErreurForcee(Commande commande, String titre, String messageIntro, String messageErreurBrut, Runnable onContinuer) {
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_conflit_suppression, null);

        TextView txtTitre = dialogView.findViewById(R.id.txt_titre_conflit);
        TextView txtIntro = dialogView.findViewById(R.id.txt_intro_conflit);
        TextView txtQuestion = dialogView.findViewById(R.id.txt_question_conflit);
        TextView txtErreurCache = dialogView.findViewById(R.id.txt_code_erreur_cache);
        LinearLayout container = dialogView.findViewById(R.id.container_commandes);
        Button btnAnnuler = dialogView.findViewById(R.id.btn_annuler_conflit);
        Button btnContinuer = dialogView.findViewById(R.id.btn_supprimer_tout_conflit);

        if (txtTitre != null) txtTitre.setText(titre);
        if (txtIntro != null) txtIntro.setText(messageIntro);
        if (txtQuestion != null) txtQuestion.setVisibility(View.GONE);

        // Affichage discret du code erreur technique
        if (txtErreurCache != null) {
            txtErreurCache.setVisibility(View.VISIBLE);
            txtErreurCache.setText(messageErreurBrut);
        }

        if (btnAnnuler != null) btnAnnuler.setVisibility(View.GONE);
        if (btnContinuer != null) btnContinuer.setText(R.string.btn_continuer);

        // Ajout du détail de la commande
        View itemView = inflater.inflate(R.layout.item_commande_conflit, container, false);
        TextView txtDate = itemView.findViewById(R.id.txt_date_conflit);
        TextView txtTotal = itemView.findViewById(R.id.txt_total_conflit);
        TextView txtArticles = itemView.findViewById(R.id.txt_articles_conflit);

        txtDate.setText(getString(R.string.dialog_conflit_commande_date, formaterDatePourAffichage(commande.getDateCommande())));
        txtTotal.setText(String.format(Locale.FRANCE, "%.2f €", commande.getTotalTTC()));

        String resume = "";
        if (commande.getLignes() != null) {
            for (int i = 0; i < commande.getLignes().size(); i++) {
                LigneCommande lc = commande.getLignes().get(i);
                if (lc.getArticle() != null) {
                    resume += "• " + lc.getQuantite() + "x " + lc.getArticle().getLabel();
                    if (i < commande.getLignes().size() - 1) resume += "\n";
                }
            }
        }
        txtArticles.setText(resume);
        container.addView(itemView);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        btnContinuer.setOnClickListener(v -> {
            dialog.dismiss();
            onContinuer.run();
        });

        dialog.show();
    }
}
