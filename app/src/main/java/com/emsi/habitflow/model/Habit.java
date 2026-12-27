/*
 * Projet : HabitFlow
 * Fichier : Habit.java
 * Description : Modèle d'une habitude (objectif chiffré, fréquence, jours,
 *               rappel, date de début), planification des jours prévus et
 *               conversions vers les codes stockés dans SQLite
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.model;

import com.emsi.habitflow.util.DateUtils;

import java.util.Arrays;
import java.util.Calendar;

/**
 * Une habitude suivie par l'utilisateur.
 * <p>
 * La catégorie et l'unité sont stockées sous forme d'index dans les tableaux
 * de ressources {@code R.array.habit_categories} et {@code R.array.habit_units} :
 * aucun texte affiché n'est donc codé en dur dans le modèle.
 * <p>
 * Les réalisations (« fait tel jour ») ne sont pas dans le modèle : elles sont
 * dans la table realisation, et les séries / taux sont calculés par
 * ProgressCalculator à partir de ces dates.
 */
public class Habit {

    /** Nombre de jours de la semaine (index 0 = lundi ... 6 = dimanche). */
    public static final int DAYS_IN_WEEK = 7;

    public static final int FREQUENCY_DAILY = 0;
    public static final int FREQUENCY_WEEKLY = 1;

    /**
     * Codes stockés dans la base (colonnes categorie, objectif_unite, frequence),
     * dans le même ordre que R.array.habit_categories / R.array.habit_units :
     * la base reste lisible et indépendante de la langue de l'interface.
     */
    public static final String[] CATEGORY_CODES = {
            "SANTE", "SPORT", "ETUDES", "BIEN_ETRE", "PRODUCTIVITE", "AUTRE"
    };
    public static final String[] UNIT_CODES = {
            "VERRES", "MINUTES", "HEURES", "PAS", "PAGES", "FOIS"
    };
    public static final String[] FREQUENCY_CODES = {"DAILY", "WEEKLY"};

    private long id;
    private String name;
    private int categoryIndex;
    private int target;
    private int unitIndex;
    private int streakGoal;
    private int frequency;
    private boolean[] days = new boolean[DAYS_IN_WEEK];
    private long startDate;
    private boolean reminderEnabled;
    private int reminderHour;
    private int reminderMinute;

    public Habit() {
        Arrays.fill(days, true);
        startDate = DateUtils.todayAtMidnight();
    }

    // ---------------------------------------------------------------------
    // Logique métier : planification
    // ---------------------------------------------------------------------

    /** Index du jour de la semaine (0 = lundi) d'une date donnée. */
    public static int dayIndexOf(Calendar calendar) {
        // Calendar.SUNDAY = 1 ... Calendar.SATURDAY = 7  ->  lundi = 0 ... dimanche = 6
        return (calendar.get(Calendar.DAY_OF_WEEK) + 5) % DAYS_IN_WEEK;
    }

    /** L'habitude est-elle prévue ce jour-là (fréquence + date de début) ? */
    public boolean isScheduledOn(Calendar day) {
        if (day.getTimeInMillis() < startDate) {
            return false;
        }
        return frequency == FREQUENCY_DAILY || days[dayIndexOf(day)];
    }

    public boolean isScheduledToday() {
        Calendar today = Calendar.getInstance();
        today.setTimeInMillis(DateUtils.todayAtMidnight());
        return isScheduledOn(today);
    }

    // ---------------------------------------------------------------------
    // Conversions modèle <-> base de données
    // ---------------------------------------------------------------------

    /** Index d'un code dans un tableau de codes ({@code defaultIndex} si inconnu). */
    public static int indexOfCode(String[] codes, String code, int defaultIndex) {
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(code)) {
                return i;
            }
        }
        return defaultIndex;
    }

    /** Code d'un index (dernier code, « AUTRE » / « FOIS », si l'index est hors limites). */
    public static String codeAt(String[] codes, int index) {
        return index >= 0 && index < codes.length ? codes[index] : codes[codes.length - 1];
    }

    /** Jours concernés sous forme de 7 caractères '0'/'1' (lundi -> dimanche), ex. « 1010100 ». */
    public String getDaysMask() {
        StringBuilder sb = new StringBuilder(DAYS_IN_WEEK);
        for (boolean day : days) {
            sb.append(day ? '1' : '0');
        }
        return sb.toString();
    }

    public void setDaysMask(String mask) {
        for (int i = 0; i < DAYS_IN_WEEK; i++) {
            days[i] = mask != null && i < mask.length() && mask.charAt(i) == '1';
        }
    }

    // ---------------------------------------------------------------------
    // Accesseurs
    // ---------------------------------------------------------------------

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getCategoryIndex() { return categoryIndex; }
    public void setCategoryIndex(int categoryIndex) { this.categoryIndex = categoryIndex; }

    public int getTarget() { return target; }
    public void setTarget(int target) { this.target = target; }

    public int getUnitIndex() { return unitIndex; }
    public void setUnitIndex(int unitIndex) { this.unitIndex = unitIndex; }

    public int getStreakGoal() { return streakGoal; }
    public void setStreakGoal(int streakGoal) { this.streakGoal = streakGoal; }

    public int getFrequency() { return frequency; }
    public void setFrequency(int frequency) { this.frequency = frequency; }

    public boolean[] getDays() { return days.clone(); }
    public void setDays(boolean[] days) { this.days = days.clone(); }

    public long getStartDate() { return startDate; }
    public void setStartDate(long startDate) { this.startDate = startDate; }

    public boolean isReminderEnabled() { return reminderEnabled; }
    public void setReminderEnabled(boolean reminderEnabled) { this.reminderEnabled = reminderEnabled; }

    public int getReminderHour() { return reminderHour; }
    public void setReminderHour(int reminderHour) { this.reminderHour = reminderHour; }

    public int getReminderMinute() { return reminderMinute; }
    public void setReminderMinute(int reminderMinute) { this.reminderMinute = reminderMinute; }
}
