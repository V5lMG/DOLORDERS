/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * ClientService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;

import org.json.JSONException;

import java.io.IOException;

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
     * Tente de créer un client.
     * Valide les données, vérifie l'existence et sauvegarde.
     *
     * @param client Le client à créer
     * @return un code indiquant le résultat (RETOUR_OK ou un code d'erreur)
     */
    public String traiterCreationClient(Client client) {
        String resultat = RETOUR_OK;

        client.setTmsSaisie(DateUtilitaire.getMaintenantDate());
        client.setTmsRemontee(DateUtilitaire.getDateTemporaire());
        client.setMajEffectue(0);
        client.setFkUserSaisie("TOTO");

        String resultatValidation = validerDonnees(client);

        if (!RETOUR_OK.equals(resultatValidation)) {
            resultat = resultatValidation;
        } else {
            try {
                boolean existe = clientStockage.clientExisteDeja(client);

                if (existe) {
                    resultat = RETOUR_CLIENT_EXISTE;
                } else {
                    clientStockage.ajouterDansLocal(client);
                }
            } catch (IOException | JSONException e) {
                resultat = RETOUR_ERREUR_TECHNIQUE;
            }
        }

        return resultat;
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