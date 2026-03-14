/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * AideUtilitaire.java
 */
package fr.dolorders.utilitaire;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Classe utilitaire pour la gestion du manuel d'utilisation au format PDF.
 * Permet de copier le manuel vers le cache pour l'ouvrir via un lecteur.
 *
 * @author Erwan Thierry
 */
public final class AideUtilitaire {

    /** Nom du fichier PDF stocke dans le dossier assets/ */
    private static final String NOM_FICHIER = "manuel.pdf";

    /**
     * Ouvre le manuel d'utilisation via une application externe.
     *
     * @param context Le contexte de l'application.
     */
    public static void ouvrirManuel(Context context) {
        File pdfFile = copierVersCache(context);

        if (pdfFile == null) {
            Toast.makeText(context, "Erreur de copie", Toast.LENGTH_SHORT).show();
        } else {
            String authority = context.getPackageName() + ".provider";
            Uri uri = FileProvider.getUriForFile(context, authority, pdfFile);

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            lancerActiviteOuverte(context, intent);
        }
    }

    /**
     * Tente de lancer l'intent d'ouverture du manuel.
     *
     * @param context Le contexte applicatif.
     * @param intent L'intent prepare.
     */
    private static void lancerActiviteOuverte(Context context, Intent intent) {
        try {
            String titre = "Consulter le manuel";
            context.startActivity(Intent.createChooser(intent, titre));
        } catch (Exception e) {
            Toast.makeText(context, "Aucun lecteur PDF", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Copie le fichier PDF depuis les assets vers le dossier de cache.
     *
     * @param context Le contexte applicatif.
     * @return L'objet File copie, ou null en cas d'erreur.
     */
    private static File copierVersCache(Context context) {
        File destination = new File(context.getCacheDir(), NOM_FICHIER);
        File resultat = destination;

        try (InputStream input = context.getAssets().open(NOM_FICHIER);
             OutputStream output = new FileOutputStream(destination)) {

            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            output.flush();

        } catch (Exception e) {
            Log.e("AideUtilitaire", "Erreur copie cache", e);
            resultat = null;
        }

        return resultat;
    }
}