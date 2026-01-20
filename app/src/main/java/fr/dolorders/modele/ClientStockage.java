package fr.dolorders.modele;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import fr.dolorders.modele.objet.Client;
import fr.dolorders.utilitaire.FichierInterneUtilitaire;
import fr.dolorders.utilitaire.JsonUtilitaire;

public class ClientStockage {

    private static final String CLE_JSON_NOM = "nom_client";
    private static final String CLE_JSON_MAIL = "email";

    private final Context context;
    private final String fichierLocal;
    private final String fichierImporte;

    public ClientStockage(Context context, String fichierLocal, String fichierImporte) {
        this.context = context;
        this.fichierLocal = fichierLocal;
        this.fichierImporte = fichierImporte;
    }

    public boolean clientExisteDeja(Client client) throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        JSONArray importes = chargerTableau(fichierImporte);

        boolean presentLocal = contientClient(locaux, client);
        boolean presentImporte = contientClient(importes, client);

        return presentLocal || presentImporte;
    }

    public void ajouterDansLocal(Client client) throws IOException, JSONException {
        JSONArray locaux = chargerTableau(fichierLocal);
        locaux.put(JsonUtilitaire.toJsonObject(client));
        FichierInterneUtilitaire.ecrireFichier(context, fichierLocal, locaux.toString());
    }

    private JSONArray chargerTableau(String nomFichier) throws IOException, JSONException {
        String contenu = FichierInterneUtilitaire.lireFichier(context, nomFichier);
        return JsonUtilitaire.toJsonArray(contenu);
    }

    private boolean contientClient(JSONArray tableau, Client nouveau) throws JSONException {
        String nomNouveau = nouveau.getNom();
        String mailNouveau = nouveau.getMail();

        boolean existe = false;
        int i = 0;

        while (i < tableau.length()) {
            JSONObject objet = tableau.getJSONObject(i);

            String nom = objet.optString(CLE_JSON_NOM, "");
            String mail = objet.optString(CLE_JSON_MAIL, "");

            if (nomNouveau.equals(nom) && mailNouveau.equals(mail)) {
                existe = true;
            }

            i++;
        }

        return existe;
    }
}
