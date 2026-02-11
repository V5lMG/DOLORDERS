package fr.dolorders.modele.service;

import android.content.Context;
import android.net.Uri;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.List;
import java.util.Map;
import fr.dolorders.modele.objet.Commande;
import fr.dolorders.modele.objet.LigneCommande;
import fr.dolorders.utilitaire.DateUtilitaire;

public class CommandeTeleversementService {

    private final Context appContext;
    private final ApiService apiService;
    private final FichierService fichierService;
    private final CommandeService commandeService;
    private RequestQueue fileRequete;

    public CommandeTeleversementService(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = new ApiService(context);
        this.fichierService = new FichierService(context);
        this.commandeService = new CommandeService(context);
    }

    public interface OnSyncListener {
        void onProgress(int actuel, int total);
        void onTermine();
        void onErreur(String message);
    }

    public void lancerSynchronisation(List<Commande> commandes, OnSyncListener listener) {
        if (commandes == null || commandes.isEmpty()) {
            listener.onTermine();
            return;
        }
        traiterProchaineCommande(commandes, 0, listener);
    }

    private void traiterProchaineCommande(List<Commande> liste, int index, OnSyncListener listener) {
        if (index >= liste.size()) {
            listener.onTermine();
            return;
        }

        Commande commande = liste.get(index);

        // Étape 1 : Envoi au module natif "orders"
        envoyerCommandeNative(commande,
                idCommande -> executerEtape2(commande, idCommande, true, liste, index, listener),
                error -> executerEtape2(commande, 0, false, liste, index, listener)
        );
    }

    private void executerEtape2(Commande commande, int idCommandeErp, boolean etape1Ok, List<Commande> liste, int index, OnSyncListener listener) {
        List<LigneCommande> lignes = commande.getLignes();

        // Envoi récursif des lignes vers le module custom
        envoyerLignesVersModuleCustom(commande, lignes, 0, idCommandeErp, etape1Ok, success -> {
            if (etape1Ok) {
                //commandeService.supprimerCommande(commande); Supprimer
            }
            listener.onProgress(index + 1, liste.size());
            traiterProchaineCommande(liste, index + 1, listener);
        }, error -> {
            String detail = apiService.messageLisibleVolley("Module Historique", error);
            listener.onErreur("Erreur sur commande " + commande.getIdLocal() + " : " + detail);
        });
    }

    private void envoyerLignesVersModuleCustom(Commande cmd, List<LigneCommande> lignes, int idx, int idErp, boolean etape1Ok, Response.Listener<Boolean> cb, Response.ErrorListener err) {
        if (idx >= lignes.size()) {
            cb.onResponse(true);
            return;
        }

        LigneCommande ligne = lignes.get(idx);
        String url = buildUrl(fichierService.getUrlCourante(), "dolcustomersapi/dol_clients"); // Ton endpoint historique

        JSONObject body = preparerJsonHistorique(cmd, ligne, idErp, etape1Ok);

        StringRequest req = new StringRequest(Request.Method.POST, url,
                resp -> envoyerLignesVersModuleCustom(cmd, lignes, idx + 1, idErp, etape1Ok, cb, err),
                err) {
            @Override
            public byte[] getBody() { return body.toString().getBytes(); }
            @Override
            public String getBodyContentType() { return "application/json; charset=utf-8"; }
            @Override
            public Map<String, String> getHeaders() { return apiService.buildDolibarrHeaders(fichierService.getToken()); }
        };
        getFileRequete().add(req);
    }

    private void envoyerCommandeNative(Commande cmd, Response.Listener<Integer> success, Response.ErrorListener error) {
        String url = buildUrl(fichierService.getUrlCourante(), "orders");
        JSONObject body = preparerJsonNative(cmd);

        StringRequest req = new StringRequest(Request.Method.POST, url,
                resp -> {
                    try {
                        success.onResponse(Integer.parseInt(resp.trim().replace("\"", "")));
                    } catch (Exception e) {
                        error.onErrorResponse(new VolleyError("ID invalide"));
                    }
                }, error) {
            @Override
            public byte[] getBody() { return body.toString().getBytes(); }
            @Override
            public String getBodyContentType() { return "application/json; charset=utf-8"; }
            @Override
            public Map<String, String> getHeaders() { return apiService.buildDolibarrHeaders(fichierService.getToken()); }
        };
        getFileRequete().add(req);
    }

    private JSONObject preparerJsonNative(Commande c) {
        JSONObject json = new JSONObject();
        try {
            json.put("socid", c.getIdClient());
            json.put("date", System.currentTimeMillis() / 1000L); // Timestamp actuel
            json.put("type", "0");

            JSONArray lines = new JSONArray();
            for (LigneCommande l : c.getLignes()) {
                JSONObject line = new JSONObject();
                line.put("fk_product", l.getArticle().getId());
                line.put("qty", l.getQuantite());
                line.put("subprice", l.getPrixUnitaire());
                line.put("tva_tx", l.getArticle().getTvaTx());
                line.put("remise_percent", l.getPourcentageRemise());

                // Champs de sécurité Dolibarr
                line.put("id", null);
                line.put("product_type", "0");
                line.put("desc", "");
                line.put("vat_src_code", "");
                line.put("localtax1_tx", "0");
                line.put("localtax2_tx", "0");
                line.put("info_bits", "0");
                line.put("fk_remise_except", null);
                line.put("date_start", null);
                line.put("date_end", null);
                line.put("rang", "0");
                line.put("special_code", "0");
                line.put("fk_fournprice", null);
                line.put("pa_ht", "0");
                line.put("label", "");
                line.put("array_options", new JSONArray());
                line.put("fk_unit", null);
                lines.put(line);
            }
            json.put("lines", lines);
        } catch (JSONException ignored) {}
        return json;
    }

    private JSONObject preparerJsonHistorique(Commande c, LigneCommande l, int idErp, boolean etape1Ok) {
        JSONObject json = new JSONObject();
        try {
            json.put("ref", "HIST-" + (System.currentTimeMillis()/1000) + "-" + idErp);
            json.put("id_client", c.getIdClient());
            json.put("nom_client", c.getNomClient());
            json.put("id_commande", idErp == 0 ? "" : String.valueOf(idErp));
            json.put("date_commande", System.currentTimeMillis() / 1000L);

            json.put("code_article", l.getArticle().getId());
            json.put("product_ref", l.getArticle().getRef());
            json.put("libelle_article", l.getArticle().getLabel());
            json.put("quantite_commande", l.getQuantite());
            json.put("prix_unitaire", l.getPrixUnitaire());
            json.put("remise", l.getPourcentageRemise());

            json.put("date_saisie", System.currentTimeMillis() / 1000L);
            json.put("date_creation", System.currentTimeMillis() / 1000L);
            json.put("fk_user_saisie", c.getFkUserSaisie());
            json.put("maj_effectue", etape1Ok ? "1" : "0");
        } catch (JSONException ignored) {}
        return json;
    }

    private String buildUrl(String baseUrl, String path) {
        return Uri.parse(apiService.nettoyerBaseUrl(baseUrl))
                .buildUpon().appendEncodedPath(path).build().toString();
    }

    private RequestQueue getFileRequete() {
        if (fileRequete == null) fileRequete = Volley.newRequestQueue(appContext);
        return fileRequete;
    }
}