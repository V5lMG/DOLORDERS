/*
 * Pas de copyright ni de droit d'auteur           09/02/2026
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
    public static final String RETOUR_ERREUR_TECHNIQUE = "ERREUR_TECHNIQUE";
    public static final String RETOUR_CLIENT_EXISTE = "CLIENT_EXISTE";

    public static final String RETOUR_NOM_OBLIGATOIRE = "NOM_OBLIGATOIRE";
    public static final String RETOUR_ADRESSE_OBLIGATOIRE = "ADRESSE_OBLIGATOIRE";
    public static final String RETOUR_VILLE_OBLIGATOIRE = "VILLE_OBLIGATOIRE";
    public static final String RETOUR_CP_OBLIGATOIRE = "CP_OBLIGATOIRE";
    public static final String RETOUR_CP_FORMAT = "CP_FORMAT";

    public static final String PREFIXE_TEL = "TEL_";
    public static final String PREFIXE_MAIL = "MAIL_";

    /** Tableaux de constantes pour un retour propre et sans instanciation inutile. */
    private static final String[] AUCUNE_ERREUR = {};
    private static final String[] ERR_TECHNIQUE = {
            RETOUR_ERREUR_TECHNIQUE
    };
    private static final String[] ERR_EXISTE = {
            RETOUR_CLIENT_EXISTE
    };

    /** Service de stockage. */
    private final ClientStockage clientStockage;

    /** Service pour le nom, prénom et l'id de l'utilisateur. */
    private final PreferenceService preferenceService;

    /**
     * Constructeur du service.
     *
     * @param context contexte de l'application
     */
    public ClientService(Context context) {
        this.clientStockage = new ClientStockage(context, NOM_FICHIER_CLIENTS, NOM_FICHIER_CLIENTS_IMPORTE);
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Tente de créer ou de modifier un client.
     *
     * @param client Le client à traiter
     * @return un tableau de codes indiquant le résultat (vide si succès)
     */
    public String[] traiterEnregistrementClient(Client client) {
        client.setCommercialName(preferenceService.getNomPrenomUtilisateur());
        client.setFkUserSaisie(preferenceService.getUtilisateurId());
        preparerHorodatages(client);

        String[] erreurs = validerDonnees(client);

        if (erreurs.length > 0) {
            return erreurs;
        }

        return executerPersistance(client);
    }

    /**
     * Gère l'écriture réelle dans le stockage et la détection de doublons.
     *
     * @param client Le client à enregistrer
     * @return tableau de codes d'erreurs (ERR_EXISTE, ERR_TECHNIQUE ou AUCUNE_ERREUR)
     */
    private String[] executerPersistance(Client client) {
        boolean estModif = (client.getMajEnCours() == 1);

        try {
            // Lors d'une création (pas de majEnCours), on vérifie le doublon AVANT d'ajouter.
            // Lors d'une modification, on vérifie si un AUTRE client possède déjà ces infos.
            if (clientStockage.clientExisteDeja(client)) {
                return ERR_EXISTE;
            }

            if (estModif) {
                clientStockage.modifierDansLocal(client);
                client.setMajEnCours(0);
            } else {
                clientStockage.ajouterDansLocal(client);
            }
            return AUCUNE_ERREUR;

        } catch (IOException | JSONException e) {
            return ERR_TECHNIQUE;
        }
    }

    /**
     * Initialise les marqueurs temporels du client.
     */
    private void preparerHorodatages(Client client) {
        if (client.getMajEnCours() == 1) {
            client.setTmsModifiee(DateUtilitaire.getMaintenantDate());
        } else {
            client.setTmsSaisie(DateUtilitaire.getMaintenantDate());
        }
    }

    /**
     * Supprime un client du stockage local via son objet.
     *
     * @param client Le client à supprimer
     * @return true si la suppression a réussi, false sinon
     */
    public boolean supprimerClient(Client client) {
        if (client == null) return false;
        return supprimerClientParId(client.getId());
    }

    /**
     * Supprime un client du stockage local via son ID.
     *
     * @param id L'identifiant unique du client
     * @return true si la suppression a réussi, false sinon
     */
    public boolean supprimerClientParId(String id) {
        boolean succes;
        try {
            clientStockage.supprimerDansLocal(id);
            succes = true;
        } catch (Exception e) {
            succes = false;
        }
        return succes;
    }

    /**
     * Récupère la liste complète des clients locaux.
     */
    public List<Client> recupererTousLesClientsLocaux() {
        try {
            return clientStockage.recupererListeComplete();
        } catch (IOException | JSONException e) {
            return new ArrayList<>();
        }
    }

    /**
     * Recherche un client par son ID dans la liste locale.
     *
     * @param id L'identifiant du client à rechercher.
     * @return L'objet Client complet s'il est trouvé, sinon null.
     */
    public Client recupererClientParId(String id) {
        if (id == null || id.isEmpty()){
            return null;
        }

        List<Client> tousLesClients = recupererTousLesClientsLocaux();
        for (Client client : tousLesClients) {
            if (id.equals(client.getId())) {
                return client;
            }
        }
        return null;
    }

    /**
     * Valide les règles métier sur les champs (Validation cumulative).
     */
    private String[] validerDonnees(Client client) {
        List<String> erreurs = new ArrayList<>();

        if (estVide(client.getNom())) {
            erreurs.add(RETOUR_NOM_OBLIGATOIRE);
        }
        if (estVide(client.getAdresse())) {
            erreurs.add(RETOUR_ADRESSE_OBLIGATOIRE);
        }
        if (estVide(client.getVille())) {
            erreurs.add(RETOUR_VILLE_OBLIGATOIRE);
        }
        if (estVide(client.getCodePostal())) {
            erreurs.add(RETOUR_CP_OBLIGATOIRE);
        } else if (!client.getCodePostal().matches("^\\d{5}$")) {
            erreurs.add(RETOUR_CP_FORMAT);
        }

        String codeTel = client.validerTelephone();
        if (codeTel != null) {
            erreurs.add(PREFIXE_TEL + codeTel);
        }

        String codeMail = client.validerEmail();
        if (codeMail != null) {
            erreurs.add(PREFIXE_MAIL + codeMail);
        }

        return erreurs.toArray(new String[0]);
    }

    /**
     * Vérifie si une chaîne de caractères est considérée comme vide.
     *
     * @param str La chaîne de caractères à tester.
     * @return Vrai si la chaîne est nulle ou vide, faux sinon.
     */
    private boolean estVide(String str) {
        return str == null || str.trim().isEmpty();
    }
}