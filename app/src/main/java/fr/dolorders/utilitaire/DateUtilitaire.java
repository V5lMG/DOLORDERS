package fr.dolorders.utilitaire;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class DateUtilitaire {

    private static final String FORMAT_DOL_DATETIME = "yyyy-MM-dd HH:mm:ss";

    private DateUtilitaire() {
    }

    public static String getMaintenantDate() {
        SimpleDateFormat sdf = new SimpleDateFormat(FORMAT_DOL_DATETIME, Locale.ROOT);
        return sdf.format(new Date());
    }

    public static String getDateTemporaire() {
        SimpleDateFormat sdf = new SimpleDateFormat(FORMAT_DOL_DATETIME, Locale.ROOT);
        return sdf.format(new Date(-30610224000000L)); // 01/01/1001 00:00:00
    }
}
