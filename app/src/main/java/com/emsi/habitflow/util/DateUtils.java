/*
 * Projet : HabitFlow
 * Fichier : DateUtils.java
 * Description : Fonctions utilitaires de manipulation et de formatage des dates
 *               et heures (format français)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.util;

import android.content.Context;

import com.emsi.habitflow.R;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    private DateUtils() {
    }

    /** Aujourd'hui à 00:00:00.000 (en millisecondes). */
    public static long todayAtMidnight() {
        return atMidnight(Calendar.getInstance()).getTimeInMillis();
    }

    public static Calendar atMidnight(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    /** Ex. « dimanche 6 décembre 2026 ». */
    public static String formatFullDate(long millis) {
        return DateFormat.getDateInstance(DateFormat.FULL, Locale.FRANCE).format(new Date(millis));
    }

    /** Ex. « 6 déc. 2026 ». */
    public static String formatShortDate(long millis) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.FRANCE).format(new Date(millis));
    }

    /** Ex. « 09:05 » (format défini dans strings.xml). */
    public static String formatTime(Context context, int hour, int minute) {
        return context.getString(R.string.format_time, hour, minute);
    }
}
