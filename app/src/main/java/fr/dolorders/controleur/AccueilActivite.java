package fr.dolorders.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import fr.dolorders.R;
import fr.dolorders.modele.service.NotificationService;
import fr.dolorders.modele.service.ReseauService;
import fr.dolorders.modele.service.SyncService;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.modele.stockage.ArticleStockage;
import fr.dolorders.modele.stockage.StockageSession;

public class AccueilActivite extends BaseActivite {

    private TextView texteStatutConnexion;

    private final ReseauService reseauService = new ReseauService();

    private SyncService syncService;

    private NotificationService notificationService;

    @Override
    protected int getLayoutContenu() { return R.layout.accueil; }

    @Override
    protected int getNumeroPageAide() {
        return 1;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configurerEntete(0, 0, false);

        binderVuesAccueil();
        appliquerStatutConnexion(reseauService.estConnecte());

        ClientStockage clientStockage = new ClientStockage(this, "clients_local.json", "clients_importe.json");
        ArticleStockage articleStockage = new ArticleStockage(this);
        StockageSession stockageSession = new StockageSession(this);
        syncService = new SyncService(this, clientStockage, articleStockage, stockageSession);
        notificationService = new NotificationService(this);
    }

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

    @Override
    protected void onStop() {
        super.onStop();
        reseauService.arreterSurveillance(this);
    }

    private void binderVuesAccueil() {
        texteStatutConnexion = findViewById(R.id.texte_statut_connexion);
    }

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

    public void onClickCreerClient(View v) {
        startActivity(new Intent(this, ClientActivite.class));
    }

    public void onClickCreerCommande(View v) {
        startActivity(new Intent(this, CommandeActivite.class));
    }

    public void onClickEnvoyerDonnees(View v) {
        startActivity(new Intent(this, DonneeAEnvoyerActivite.class));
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
                    getString(R.string.sync_msg_erreur_internet_titre),
                    getString(R.string.sync_msg_erreur_internet)
            );
            return;
        }

        v.setEnabled(false);

        notificationService.demarrerMultiSynchronisation(() -> {
            // Action au clic sur "TERMINER"
            v.setEnabled(true);
        });

        syncService.synchroniserClients(
            msgSucces -> {
                notificationService.setClientsTermine(true, msgSucces);
            },
            msgErreur -> {
                String messageClair;
                if (!reseauService.estConnecte()) {
                    messageClair = getString(R.string.sync_msg_erreur_connexion);
                } else {
                    messageClair = getString(R.string.sync_msg_erreur_serveur);
                }
                notificationService.setClientsTermine(false, messageClair);
            }
        );

        syncService.synchroniserArticles(
            msgSucces -> {
                notificationService.setArticlesTermine(true, msgSucces);
            },
            msgErreur -> {
                String messageClair;
                if (!reseauService.estConnecte()) {
                    messageClair = getString(R.string.sync_msg_erreur_connexion);
                } else {
                    messageClair = getString(R.string.sync_msg_erreur_serveur);
                }
                notificationService.setArticlesTermine(false, messageClair);
            }
        );
    }
}
