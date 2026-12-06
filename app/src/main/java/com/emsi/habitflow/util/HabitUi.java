/*
 * Projet : HabitFlow
 * Fichier : HabitUi.java
 * Description : Conversion d'une habitude en textes et icônes affichables
 *               (catégorie, unité, objectif, fréquence, rappel)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.util;

import android.content.Context;

import androidx.annotation.DrawableRes;

import com.emsi.habitflow.R;
import com.emsi.habitflow.model.Habit;

/**
 * Regroupe la mise en forme commune à la liste, au détail et aux statistiques,
 * pour ne pas dupliquer ce code dans chaque écran.
 */
public final class HabitUi {

    /** Icône de chaque catégorie, dans l'ordre de R.array.habit_categories. */
    private static final int[] CATEGORY_ICONS = {
            R.drawable.ic_cat_health,
            R.drawable.ic_cat_sport,
            R.drawable.ic_cat_study,
            R.drawable.ic_cat_wellbeing,
            R.drawable.ic_cat_productivity,
            R.drawable.ic_cat_other
    };

    private HabitUi() {
    }

    @DrawableRes
    public static int categoryIcon(Habit habit) {
        int i = habit.getCategoryIndex();
        return i >= 0 && i < CATEGORY_ICONS.length ? CATEGORY_ICONS[i] : R.drawable.ic_cat_other;
    }

    public static String categoryLabel(Context context, Habit habit) {
        return arrayItem(context, R.array.habit_categories, habit.getCategoryIndex());
    }

    public static String unitLabel(Context context, Habit habit) {
        return arrayItem(context, R.array.habit_units, habit.getUnitIndex());
    }

    /** Ex. « 8 verres par jour ». */
    public static String targetLabel(Context context, Habit habit) {
        return context.getString(R.string.format_target, habit.getTarget(), unitLabel(context, habit));
    }

    /** « Quotidienne » ou « Hebdo : L M V ». */
    public static String frequencyLabel(Context context, Habit habit) {
        if (habit.getFrequency() == Habit.FREQUENCY_DAILY) {
            return context.getString(R.string.frequency_daily);
        }
        String[] letters = context.getResources().getStringArray(R.array.day_letters);
        boolean[] days = habit.getDays();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < days.length; i++) {
            if (days[i]) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(letters[i]);
            }
        }
        return context.getString(R.string.format_weekly, sb.toString());
    }

    /** « Rappel à 09:00 » ou « Aucun rappel ». */
    public static String reminderLabel(Context context, Habit habit) {
        if (!habit.isReminderEnabled()) {
            return context.getString(R.string.reminder_none);
        }
        return context.getString(R.string.format_reminder,
                DateUtils.formatTime(context, habit.getReminderHour(), habit.getReminderMinute()));
    }

    /** Pourcentage entier, 0 si rien n'était prévu. */
    public static int percent(int done, int total) {
        return total == 0 ? 0 : Math.round(done * 100f / total);
    }

    private static String arrayItem(Context context, int arrayRes, int index) {
        String[] items = context.getResources().getStringArray(arrayRes);
        return index >= 0 && index < items.length ? items[index] : items[items.length - 1];
    }
}
