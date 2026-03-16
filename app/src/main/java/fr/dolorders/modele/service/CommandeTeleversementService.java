/*
 * Pas de copyright ni de droit d'auteur
 * CommandeTeleversementService.java
 */
package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.modele.stockage.ClientStockage;
import fr.dolorders.utilitaire.DateUtilitaire;

/**
 * Service gerant l'envoi des commandes locales vers Dolibarr.
 * Envoie d'abord la commande native puis l'historique personnalise.
 *
 * @author Valentin Munier-Génie
 */
public class CommandeTeleversementService {

    private static final String TAG = "CommandeTeleversement";

    private final Context appContext;
    private final ApiService apiService;
    private final PreferenceService preferenceService;
    private final CommandeService commandeService;
    private final ClientStockage clientStockage;
    private RequestQueue fileRequete;

    /**
     * Initialise les differents services requis.
     *
     * @param context Contexte Android
     */
    public CommandeTeleversementService(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = new ApiService(context);
        this.preferenceService = new PreferenceService(context);
        this.commandeService = new CommandeService(context);
        this.clientStockage = new ClientStockage(
                context,
                "clients_local.json",
                "clients_importe.json"
        );
    }

    /**
     * Interface de rappel pour le suivi de l'envoi.
     */
    public interface OnSyncListener {
        /** Notifie la progression. */
        void onProgress(int actuel, int total);
        /** Fin du processus avec bilan des erreurs. */
        void onTermine(Map<Commande, String> erreurs);
        /** Cas specifique d'un client introuvable sur le serveur. */
        void onClientInexistant(Commande commande, Runnable onComplete);
    }

    /**
     * Lance l'envoi sequentiel d'une liste de commandes.
     *
     * @param commandes Liste a envoyer
     * @param listener Ecouteur de progression
     */
    public void lancerSynchronisation(
            List<Commande> commandes,
            OnSyncListener listener) {

        if (commandes == null || commandes.isEmpty()) {
            listener.onTermine(new HashMap<>());
        } else {
            traiterProchaineCommande(
                    commandes, 0, listener, new HashMap<>()
            );
        }
    }

    /**
     * Traite la commande de facon recursive pour eviter la surcharge reseau.
     *
     * @param liste Liste complete
     * @param index Index courant
     * @param listener Ecouteur
     * @param erreurs Map d'erreurs
     */
    private void traiterProchaineCommande(
            List<Commande> liste,
            int index,
            OnSyncListener listener,
            Map<Commande, String> erreurs) {

        if (index >= liste.size()) {
            listener.onTermine(erreurs);
        } else {
            Commande commande = liste.get(index);
            Runnable actionSuivante = () -> traiterProchaineCommande(
                    liste, index + 1, listener, erreurs
            );

            envoyerCommandeNative(commande,
                    idCommande -> executerEtape2(
                            commande, idCommande, liste,
                            index, listener, erreurs
                    ),
                    error -> {
                        if (estErreurClientInexistant(error)) {
                            listener.onClientInexistant(
                                    commande, actionSuivante
                            );
                        } else {
                            String msg = apiService.messageLisibleVolley(
                                    "API Native", error
                            );
                            erreurs.put(commande, msg);
                            executerEtape2(commande, 0, liste, index, listener, erreurs);
                            //listener.onProgress(index + 1, liste.size());
                            //actionSuivante.run(); TODO
                        }
                    }
            );
        }
    }

    /**
     * Envoie l'historique apres la creation native.
     *
     * @param commande      La commande concernee
     * @param idCommandeErp L'ID de la commande cote Dolibarr
     * @param liste         Liste globale
     * @param index         Index courant
     * @param listener      Ecouteur
     * @param erreurs       Map d'erreurs
     */
    private void executerEtape2(
            Commande commande,
            int idCommandeErp,
            List<Commande> liste,
            int index,
            OnSyncListener listener,
            Map<Commande, String> erreurs) {

        boolean etape1Ok = idCommandeErp != 0;
        List<LigneCommande> lignes = commande.getLignes();
        Runnable actionSuivante = () -> traiterProchaineCommande(
                liste, index + 1, listener, erreurs
        );

        envoyerLignesVersModuleCustom(
                commande, lignes, 0, idCommandeErp, etape1Ok,
                success -> {
                    commandeService.supprimerCommande(commande);
                    listener.onProgress(index + 1, liste.size());
                    actionSuivante.run();
                },
                error -> {
                    String msg = apiService.messageLisibleVolley(
                            "API Custom", error
                    );
                    erreurs.put(commande, msg);
                    listener.onProgress(index + 1, liste.size());
                    actionSuivante.run();
                }
        );
    }

    /**
     * Tente d'identifier si l'erreur vient d'un client (socid) introuvable.
     *
     * @param error L'erreur Volley
     * @return True si le client semble inconnu
     */
    private boolean estErreurClientInexistant(VolleyError error) {
        boolean inexistant = false;

        if (error != null && error.networkResponse != null) {
            if (error.networkResponse.statusCode == 404) {
                inexistant = true;
            } else if (error.networkResponse.data != null) {
                String body = new String(
                        error.networkResponse.data,
                        StandardCharsets.UTF_8
                ).toLowerCase();

                if (body.contains("socid")
                        || body.contains("not found")
                        || body.contains("thirdparty")) {
                    inexistant = true;
                }
            }
        }
        return inexistant;
    }

    /**
     * Envoie recursivement les lignes de la commande au module historique.
     *
     * @param cmd La commande
     * @param lignes Ses lignes
     * @param idx Index de la ligne courante
     * @param idErp L'ID Dolibarr de la commande
     * @param etape1Ok Statut de la creation native
     * @param cb Callback de succes final
     * @param err Callback d'erreur
     */
    private void envoyerLignesVersModuleCustom(
            Commande cmd,
            List<LigneCommande> lignes,
            int idx,
            int idErp,
            boolean etape1Ok,
            Response.Listener<Boolean> cb,
            Response.ErrorListener err) {
        if (idx >= lignes.size()) {
            Log.d(TAG, "Toutes les lignes ont été envoyées avec succès.");
            cb.onResponse(true);
            return;
        }
        LigneCommande ligne = lignes.get(idx);
        String url = buildUrl(preferenceService.getUrlCourante(), "dolordersapi/dol_commandes");
        JSONObject body = preparerJsonHistorique(cmd, ligne, idErp, etape1Ok);

        Log.d(TAG, "Envoi Ligne " + (idx + 1) + "/" + lignes.size() + " vers : " + url);

        StringRequest req = new StringRequest(
                Request.Method.POST,
                url,
                resp -> {
                    Log.d(TAG, "Réponse serveur (Ligne " + idx + ") : " + resp);
                    envoyerLignesVersModuleCustom(cmd, lignes, idx + 1, idErp, etape1Ok, cb, err);
                },
                volleyError -> {
                    if (volleyError.networkResponse != null && volleyError.networkResponse.data != null) {
                        try {
                            String errorBody = new String(volleyError.networkResponse.data, StandardCharsets.UTF_8);
                            Log.e(TAG, "---------- ERREUR SERVEUR (MODULE 2) ----------");
                            Log.e(TAG, "STATUS CODE : " + volleyError.networkResponse.statusCode);
                            Log.e(TAG, "BODY : " + errorBody);
                            Log.e(TAG, "JSON ENVOYÉ : " + body.toString());
                            Log.e(TAG, "------------------------------------------------");
                        } catch (Exception e) {
                            Log.e(TAG, "Erreur lors de la lecture du body d'erreur", e);
                        }
                    } else {
                        Log.e(TAG, "Erreur réseau sans réponse serveur : " + volleyError.getMessage());
                    }
                    err.onErrorResponse(volleyError);
                }
        ) {
            @Override
            public byte[] getBody() {
                return body.toString().getBytes(StandardCharsets.UTF_8);
            }
            @Override
            public String getBodyContentType() {
                return "application/json; charset=utf-8";
            }
            @Override
            public Map<String, String> getHeaders() {
                String token = preferenceService.getToken();
                return apiService.buildDolibarrHeaders(token);
            }
        };
        req.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                10000,
                0,
                1.0f
        ));
        getFileRequete().add(req);
    }

    /**
     * Envoie la commande a l'API native (orders) de Dolibarr.
     *
     * @param cmd La commande
     * @param success Callback avec l'ID genere
     * @param error Callback d'erreur
     */
    private void envoyerCommandeNative(
            Commande cmd,
            Response.Listener<Integer> success,
            Response.ErrorListener error) {

        String baseUrl = preferenceService.getUrlCourante();
        String url = buildUrl(baseUrl, "orders");
        JSONObject body = preparerJsonNative(cmd);

        StringRequest req = new StringRequest(
                Request.Method.POST, url,
                resp -> traiterReponseNative(resp, cmd, success, error),
                error) {
            @Override
            public byte[] getBody() {
                return body.toString().getBytes();
            }
            @Override
            public String getBodyContentType() {
                return "application/json; charset=utf-8";
            }
            @Override
            public Map<String, String> getHeaders() {
                String token = preferenceService.getToken();
                return apiService.buildDolibarrHeaders(token);
            }
        };

        req.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                10000, 0, 1.0f
        ));
        getFileRequete().add(req);
    }

    /**
     * Extrait l'ID de la commande native depuis la reponse serveur.
     *
     * @param resp La reponse texte
     * @param cmd La commande
     * @param success Callback de succes
     * @param error Callback d'erreur
     */
    private void traiterReponseNative(
            String resp,
            Commande cmd,
            Response.Listener<Integer> success,
            Response.ErrorListener error) {
        try {
            String clean = resp.replaceAll("<[^>]*>", "").trim();
            java.util.regex.Pattern p = java.util.regex.Pattern
                    .compile("(\\d+)$");
            java.util.regex.Matcher m = p.matcher(clean);

            if (m.find()) {
                String matchStr = Objects.requireNonNull(m.group(1));
                int idFinal = Integer.parseInt(matchStr);
                cmd.setTmsRemontee(DateUtilitaire.getMaintenantDate());
                success.onResponse(idFinal);
            } else {
                String msg = "ID non trouvé dans la réponse: " + clean;
                error.onErrorResponse(new VolleyError(msg));
            }
        } catch (Exception e) {
            error.onErrorResponse(new VolleyError(e.getMessage()));
        }
    }

    /**
     * Retrouve l'ID distant (socid) du client associe.
     *
     * @param c La commande
     * @return L'identifiant (ID local ou ID distant si trouve)
     */
    private String resoudreSocid(Commande c) {
        String idFinal = c.getIdClient();
        try {
            List<Client> importes = clientStockage.recupererListeImportee();
            boolean trouve = false;
            int i = 0;

            while (i < importes.size() && !trouve) {
                Client cl = importes.get(i);
                boolean memeNom = cl.getNom() != null
                        && cl.getNom().equalsIgnoreCase(c.getNomClient());

                if (memeNom) {
                    idFinal = cl.getId();
                    trouve = true;
                }
                i++;
            }
        } catch (Exception e) {
            Log.e(TAG, "Erreur resolution socid pour " + c.getNomClient(), e);
        }
        return idFinal;
    }

    /**
     * Prepare le JSON pour l'API native (orders).
     *
     * @param c La commande
     * @return Le payload JSON
     */
    private JSONObject preparerJsonNative(Commande c) {
        JSONObject json = new JSONObject();
        try {
            json.put("socid", resoudreSocid(c));
            json.put("date", System.currentTimeMillis() / 1000L);
            json.put("type", "0");

            JSONArray lines = new JSONArray();
            for (LigneCommande l : c.getLignes()) {
                JSONObject line = new JSONObject();
                line.put("fk_product", l.getArticle().getId());
                line.put("qty", l.getQuantite());
                line.put("subprice", l.getPrixUnitaire());
                line.put("tva_tx", l.getArticle().getTvaTx());
                line.put("remise_percent", l.getPourcentageRemise());
                line.put("id", "auto");
                line.put("product_type", "0");
                lines.put(line);
            }
            json.put("lines", lines);
        } catch (JSONException e) {
            Log.e(TAG, "Erreur JSON Native", e);
        }
        return json;
    }

    /**
     * Prepare le JSON pour le module DolOrders (historique ligne par ligne).
     *
     * @param c La commande
     * @param l La ligne
     * @param idErp L'ID Dolibarr
     * @param etape1Ok Resultat de l'etape 1
     * @return Le payload JSON
     */
    private JSONObject preparerJsonHistorique(
            Commande c, LigneCommande l, int idErp, boolean etape1Ok) {

        JSONObject json = new JSONObject();
        try {
            String socid = resoudreSocid(c);
            //boolean hasSocid = socid != null && !socid.isEmpty();
            //String nomAafficher = hasSocid ? socid : c.getNomClient();
            long ts = System.currentTimeMillis() / 1000;

            json.put("ref", "HIST-" + ts + "-" + idErp);
            json.put("id_client", etape1Ok ? socid : "");

            String idCmdStr = idErp == 0 ? "" : String.valueOf(idErp);
            json.put("id_commande", idCmdStr);
            json.put("nom_client", c.getNomClient());
            json.put("date_commande", c.getDateCommande());
            json.put("code_article", l.getArticle().getId());
            json.put("product_ref", l.getArticle().getRef());
            json.put("libelle_article", l.getArticle().getLabel());
            json.put("quantite_commande", l.getQuantite());
            json.put("prix_unitaire", l.getPrixUnitaire());
            json.put("remise", l.getPourcentageRemise());
            json.put("date_saisie", l.getTmsSaisie());
            json.put("date_creation", etape1Ok ? c.getTmsRemontee() : DateUtilitaire.getMaintenantDate());
            json.put("fk_user_saisie", c.getFkUserSaisie());
            json.put("maj_effectue", etape1Ok ? "1" : "0");
        } catch (JSONException e) {
            Log.e(TAG, "Erreur JSON Historique", e);
        }
        return json;
    }

    /**
     * Construit l'URL complete.
     *
     * @param baseUrl L'URL racine
     * @param path Le chemin d'API
     * @return L'URL formatee
     */
    private String buildUrl(String baseUrl, String path) {
        String base = apiService.nettoyerBaseUrl(baseUrl);
        return Uri.parse(base).buildUpon()
                .appendEncodedPath(path).build().toString();
    }

    /**
     * Instancie ou retourne la file d'attente Volley.
     *
     * @return La file de requetes
     */
    private RequestQueue getFileRequete() {
        if (fileRequete == null) {
            fileRequete = Volley.newRequestQueue(appContext);
        }
        return fileRequete;
    }
}