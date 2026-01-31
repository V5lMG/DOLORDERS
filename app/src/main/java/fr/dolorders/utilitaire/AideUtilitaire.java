/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * AideUtilitaire.java
 */
package fr.dolorders.utilitaire;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Classe utilitaire pour la gestion du manuel d'utilisation au format PDF.
 * Cette classe permet de copier le fichier PDF depuis les ressources (assets)
 * vers le cache de l'application, puis de l'ouvrir via une application tierce
 * (lecteur PDF) en tentant de cibler une page spécifique.
 *
 * @author Erwan Thierry
 */
public final class AideUtilitaire {

    /** Nom du fichier PDF stocké dans le dossier assets/ */
    private static final String NOM_FICHIER = "manuel.pdf";

    /**
     * Ouvre le manuel d'utilisation via une application externe.
     * <p>
     * Cette méthode effectue les actions suivantes :
     * 1. Copie le fichier des assets vers le cache (pour qu'il soit accessible).
     * 2. Génère une URI sécurisée via {@link FileProvider}.
     * 3. Lance un Intent pour ouvrir le PDF avec un lecteur installé.
     * <p>
     * Note : L'ouverture à la page précise dépend de l'application tierce utilisée.
     * (Fonctionne avec Adobe Acrobat, mais souvent ignoré par Google Drive Viewer).
     *
     * @param context    Le contexte de l'application (l'Activité appelante).
     * @param numeroPage Le numéro de la page à afficher (1 pour la première page).
     */
    public static void ouvrirManuel(Context context, int numeroPage) {
        File pdfFile = copierVersCache(context);

        if (pdfFile == null) {
            Toast.makeText(context, "Erreur lors de la copie du manuel", Toast.LENGTH_SHORT).show();
            return;
        }

        // Création de l'URI sécurisée pour partager le fichier avec une autre application
        Uri uri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".provider",
                pdfFile
        );

        // Préparer l'ouverture externe
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        // Tente de forcer l'ouverture à la page spécifique (support variable selon les lecteurs)
        intent.putExtra("page", numeroPage);

        try {
            context.startActivity(Intent.createChooser(intent, "Consulter le manuel"));
        } catch (Exception e) {
            Toast.makeText(context, "Aucune application PDF trouvée", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Copie le fichier PDF depuis les "assets" vers le dossier de cache de l'application.
     * <p>
     * Cette étape est indispensable car les applications tiers ne peuvent pas
     * lire directement les fichiers compressés dans l'APK (assets).
     * Le fichier est écrasé à chaque appel pour garantir que l'utilisateur
     * consulte toujours la dernière version du manuel.
     *
     * @param context Le contexte nécessaire pour accéder aux assets et au cache.
     * @return L'objet {@link File} pointant vers le fichier copié, ou null en cas d'erreur.
     */
    private static File copierVersCache(Context context) {
        File file = new File(context.getCacheDir(), NOM_FICHIER);

        // Utilisation du try-with-resources pour fermer automatiquement les flux
        try (InputStream input = context.getAssets().open(NOM_FICHIER);
             OutputStream output = new FileOutputStream(file)) {

            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            output.flush();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
        return file;
    }
}