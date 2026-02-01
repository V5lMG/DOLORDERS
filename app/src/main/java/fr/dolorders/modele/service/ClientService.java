/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ClientService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Service gérant la logique métier liée aux clients.
 * (Validation, Vérification doublons, Persistance).
 *
 * @author Valentin Munier-Génie
 */
public class ClientService {

    /** Nom du fichier local contenant les clients saisis sur l’appareil. */
    private static final String NOM_FICHIER_CLIENTS = "clients_local.json";

    /** Nom du fichier contenant les clients importés (référence). */
    private static final String NOM_FICHIER_CLIENTS_IMPORTE = "clients_importe.json";

    /** Codes de retour pour la gestion des erreurs. */
    public static final String RETOUR_OK = "OK";
    public static final String RETOUR_ERREUR_TECHNIQUE = "ERREUR_TECHNIQUE";
    public static final String RETOUR_CLIENT_EXISTE = "CLIENT_EXISTE";

    public static final String RETOUR_NOM_OBLIGATOIRE = "NOM_OBLIGATOIRE";
    public static final String RETOUR_ADRESSE_OBLIGATOIRE = "ADRESSE_OBLIGATOIRE";
    public static final String RETOUR_VILLE_OBLIGATOIRE = "VILLE_OBLIGATOIRE";
    public static final String RETOUR_CP_OBLIGATOIRE = "CP_OBLIGATOIRE";
    public static final String RETOUR_CP_FORMAT = "CP_FORMAT";

    public static final String PREFIXE_TEL = "TEL_";
    public static final String PREFIXE_MAIL = "MAIL_";

    /** Service de stockage. */
    private final ClientStockage clientStockage;

    /**
     * Constructeur du service.
     *
     * @param context contexte de l'application
     */
    public ClientService(Context context) {
        this.clientStockage = new ClientStockage(context, NOM_FICHIER_CLIENTS, NOM_FICHIER_CLIENTS_IMPORTE);
    }

    /**
     * Tente de créer ou de modifier un client.
     *
     * @param client Le client à traiter
     * @return un code indiquant le résultat
     */
    public String traiterEnregistrementClient(Client client) {

        String resultat = RETOUR_OK;
        client.setFkUserSaisie("TOTO");

        int estUneModification = client.getMajEnCours();
        if (estUneModification == 1) {
            client.setTmsModifiee(DateUtilitaire.getMaintenantDate());
            client.setMajEnCours(0);
            client.setMajEffectue(1);
        } else {
            client.setTmsSaisie(DateUtilitaire.getMaintenantDate());
            client.setTmsRemontee(DateUtilitaire.getDateTemporaire());
        }

        String resultatValidation = validerDonnees(client);

        if (!RETOUR_OK.equals(resultatValidation)) {
            resultat = resultatValidation;
        } else {
            try {
                if (estUneModification == 1) {
                    clientStockage.modifierDansLocal(client);
                } else {
                    if (clientStockage.clientExisteDeja(client)) {
                        resultat = RETOUR_CLIENT_EXISTE;
                    } else {
                        clientStockage.ajouterDansLocal(client);
                    }
                }
            } catch (IOException | JSONException e) {
                resultat = RETOUR_ERREUR_TECHNIQUE;
            }
        }

        return resultat;
    }

    /**
     * Supprime définitivement un client du stockage local.
     * * @param client Le client à supprimer
     * @return true si la suppression a réussi
     */
    public boolean supprimerClient(Client client) {
        try {
            clientStockage.supprimerDansLocal(client.getId());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Récupère tous les clients stockés en local sous forme d'objets Java.
     *
     * @return Liste d'objets Client
     */
    public List<Client> recupererTousLesClientsLocaux() {
        List<Client> clients = new ArrayList<>();
        try {
            clients = clientStockage.recupererListeComplete();
        } catch (IOException | JSONException e) {
            // liste vide
        }
        return clients;
    }

    /**
     * Valide les règles métier sur les champs.
     *
     * @param client client à valider
     * @return RETOUR_OK si valide, sinon le code erreur
     */
    private String validerDonnees(Client client) {
        String resultat = RETOUR_OK;

        if (estVide(client.getNom())) {
            resultat = RETOUR_NOM_OBLIGATOIRE;
        } else if (estVide(client.getAdresse())) {
            resultat = RETOUR_ADRESSE_OBLIGATOIRE;
        } else if (estVide(client.getVille())) {
            resultat = RETOUR_VILLE_OBLIGATOIRE;
        } else if (estVide(client.getCodePostal())) {
            resultat = RETOUR_CP_OBLIGATOIRE;
        } else if (!client.getCodePostal().matches("^\\d{5}$")) {
            resultat = RETOUR_CP_FORMAT;
        } else {
            String codeTel = client.validerTelephone();
            String codeMail = client.validerEmail();

            if (codeTel != null) {
                resultat = PREFIXE_TEL + codeTel;
            } else if (codeMail != null) {
                resultat = PREFIXE_MAIL + codeMail;
            }
        }

        return resultat;
    }

    /**
     * Vérifie si une chaîne est vide ou nulle.
     *
     * @param str chaîne à tester
     * @return true si vide
     */
    private boolean estVide(String str) {
        boolean vide = false;
        if (str == null || str.trim().isEmpty()) {
            vide = true;
        }
        return vide;
    }
}