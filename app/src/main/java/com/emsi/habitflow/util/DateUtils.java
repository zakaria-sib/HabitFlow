/*
 * Projet : HabitFlow
 * Fichier : DateUtils.java
 * Description : Fonctions utilitaires de manipulation et de formatage des dates
 *               et heures (format français à l'écran, formats yyyy-MM-dd et
 *               HH:mm dans la base SQLite)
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

    /** Date (minuit) située {@code days} jours avant aujourd'hui (0 = aujourd'hui). */
    public static Calendar daysAgo(int days) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(todayAtMidnight());
        c.add(Calendar.DAY_OF_YEAR, -days);
        return c;
    }

    // ---------------------------------------------------------------------
    // Formats de stockage dans SQLite : 'yyyy-MM-dd' (triable) et 'HH:mm'
    // ---------------------------------------------------------------------

    /** Date du jour au format de la base, ex. « 2026-12-06 ». */
    public static String todayDb() {
        return toDbDate(Calendar.getInstance());
    }

    /** Ex. « 2026-12-06 » (construit à la main : rapide et indépendant de la langue). */
    public static String toDbDate(Calendar c) {
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH) + 1;
        int day = c.get(Calendar.DAY_OF_MONTH);
        StringBuilder sb = new StringBuilder(10);
        sb.append(year).append('-');
        if (month < 10) {
            sb.append('0');
        }
        sb.append(month).append('-');
        if (day < 10) {
            sb.append('0');
        }
        return sb.append(day).toString();
    }

    public static String toDbDate(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        return toDbDate(c);
    }

    /** « yyyy-MM-dd » -> minuit de ce jour en millisecondes (aujourd'hui si la valeur est invalide). */
    public static long fromDbDate(String value) {
        try {
            String[] parts = value.split("-");
            Calendar c = Calendar.getInstance();
            c.clear();
            c.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
            return c.getTimeInMillis();
        } catch (RuntimeException e) {
            return todayAtMidnight();
        }
    }

    /** Ex. « 09:05 ». */
    public static String toDbTime(int hour, int minute) {
        return (hour < 10 ? "0" : "") + hour + ':' + (minute < 10 ? "0" : "") + minute;
    }

    /** « HH:mm » -> {heure, minute} ; {@code fallback} si la valeur est absente ou invalide. */
    public static int[] fromDbTime(String value, int[] fallback) {
        try {
            String[] parts = value.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                return fallback;
            }
            return new int[]{hour, minute};
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    /** Ex. « 09:05 » (format défini dans strings.xml). */
    public static String formatTime(Context context, int hour, int minute) {
        return context.getString(R.string.format_time, hour, minute);
    }
}
