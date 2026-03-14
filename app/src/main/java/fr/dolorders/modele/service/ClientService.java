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
 * Service gerant la logique metier liee aux clients.
 * (Validation, Verification doublons, Persistance).
 *
 * @author Valentin Munier-Génie
 */
public class ClientService {

    /** Nom du fichier local contenant les clients saisis sur l'appareil. */
    private static final String NOM_FICHIER_CLIENTS = "clients_local.json";

    /** Nom du fichier contenant les clients importes (reference). */
    private static final String NOM_FICHIER_CLIENTS_IMPORTE =
            "clients_importe.json";

    /** Codes de retour pour la gestion des erreurs. */
    public static final String RETOUR_ERREUR_TECHNIQUE = "ERREUR_TECHNIQUE";
    public static final String RETOUR_CLIENT_EXISTE = "CLIENT_EXISTE";

    public static final String RETOUR_NOM_OBLIGATOIRE = "NOM_OBLIGATOIRE";
    public static final String RETOUR_ADRESSE_OBLIGATOIRE =
            "ADRESSE_OBLIGATOIRE";
    public static final String RETOUR_VILLE_OBLIGATOIRE = "VILLE_OBLIGATOIRE";
    public static final String RETOUR_CP_OBLIGATOIRE = "CP_OBLIGATOIRE";
    public static final String RETOUR_CP_FORMAT = "CP_FORMAT";

    public static final String PREFIXE_TEL = "TEL_";
    public static final String PREFIXE_MAIL = "MAIL_";

    /** Tableaux de constantes pour un retour propre et optimise. */
    private static final String[] AUCUNE_ERREUR = {};
    private static final String[] ERR_TECHNIQUE = {
            RETOUR_ERREUR_TECHNIQUE
    };
    private static final String[] ERR_EXISTE = {
            RETOUR_CLIENT_EXISTE
    };

    /** Service de stockage. */
    private final ClientStockage clientStockage;

    /** Service pour le nom, prenom et l'id de l'utilisateur. */
    private final PreferenceService preferenceService;

    /**
     * Constructeur du service.
     *
     * @param context Contexte de l'application
     */
    public ClientService(Context context) {
        this.clientStockage = new ClientStockage(
                context,
                NOM_FICHIER_CLIENTS,
                NOM_FICHIER_CLIENTS_IMPORTE
        );
        this.preferenceService = new PreferenceService(context);
    }

    /**
     * Tente de creer ou de modifier un client.
     *
     * @param client Le client a traiter
     * @return Un tableau de codes indiquant le resultat (vide si succes)
     */
    public String[] traiterEnregistrementClient(Client client) {
        String nomVendeur = preferenceService.getNomPrenomUtilisateur();
        client.setCommercialName(nomVendeur);

        int idUser = preferenceService.getUtilisateurId();
        client.setFkUserSaisie(idUser);

        preparerHorodatages(client);

        String[] result = validerDonnees(client);

        if (result.length == 0) {
            result = executerPersistance(client);
        }

        return result;
    }

    /**
     * Gere l'ecriture dans le stockage et la detection de doublons.
     *
     * @param client Le client a enregistrer
     * @return Tableau de codes d'erreurs
     */
    private String[] executerPersistance(Client client) {
        String[] result;
        boolean estModif = (client.getMajEnCours() == 1);

        try {
            if (clientStockage.clientExisteDeja(client)) {
                result = ERR_EXISTE;
            } else {
                if (estModif) {
                    clientStockage.modifierDansLocal(client);
                    client.setMajEnCours(0);
                } else {
                    clientStockage.ajouterDansLocal(client);
                }
                result = AUCUNE_ERREUR;
            }
        } catch (IOException | JSONException e) {
            result = ERR_TECHNIQUE;
        }

        return result;
    }

    /**
     * Initialise les marqueurs temporels du client.
     *
     * @param client L'objet a horodater
     */
    private void preparerHorodatages(Client client) {
        String maintenant = DateUtilitaire.getMaintenantDate();
        if (client.getMajEnCours() == 1) {
            client.setTmsModifiee(maintenant);
        } else {
            client.setTmsSaisie(maintenant);
        }
    }

    /**
     * Supprime un client du stockage local via son objet.
     *
     * @param client Le client a supprimer
     * @return True si la suppression a reussi, false sinon
     */
    public boolean supprimerClient(Client client) {
        boolean succes = false;
        if (client != null) {
            succes = supprimerClientParId(client.getId());
        }
        return succes;
    }

    /**
     * Supprime un client du stockage local via son ID.
     *
     * @param id L'identifiant unique du client
     * @return True si la suppression a reussi, false sinon
     */
    public boolean supprimerClientParId(String id) {
        boolean succes = false;
        try {
            clientStockage.supprimerDansLocal(id);
            succes = true;
        } catch (Exception e) {
            // L'exception est interceptee et le succes reste false
        }
        return succes;
    }

    /**
     * Recupere la liste complete des clients locaux.
     *
     * @return La liste des clients locaux ou une liste vide en cas d'erreur
     */
    public List<Client> recupererTousLesClientsLocaux() {
        List<Client> resultat;
        try {
            resultat = clientStockage.recupererListeComplete();
        } catch (IOException | JSONException e) {
            resultat = new ArrayList<>();
        }
        return resultat;
    }

    /**
     * Recherche un client par son ID dans la liste locale.
     *
     * @param id L'identifiant du client a rechercher
     * @return L'objet Client complet s'il est trouve, sinon null
     */
    public Client recupererClientParId(String id) {
        Client clientTrouve = null;

        if (id != null && !id.isEmpty()) {
            List<Client> tousLesClients = recupererTousLesClientsLocaux();
            int i = 0;
            boolean trouve = false;

            while (i < tousLesClients.size() && !trouve) {
                Client clientCourant = tousLesClients.get(i);
                if (id.equals(clientCourant.getId())) {
                    clientTrouve = clientCourant;
                    trouve = true;
                }
                i++;
            }
        }

        return clientTrouve;
    }

    /**
     * Valide les regles metier sur les champs (Validation cumulative).
     *
     * @param client Le client a valider
     * @return Tableau contenant les eventuelles erreurs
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
     * Verifie si une chaine de caracteres est consideree comme vide.
     *
     * @param str La chaine de caracteres a tester
     * @return Vrai si la chaine est nulle ou vide, faux sinon
     */
    private boolean estVide(String str) {
        return str == null || str.trim().isEmpty();
    }
}