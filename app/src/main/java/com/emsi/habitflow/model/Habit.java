/*
 * Projet : HabitFlow
 * Fichier : Habit.java
 * Description : Modèle d'une habitude (objectif chiffré, fréquence, jours,
 *               rappel, historique des 30 derniers jours) et calcul des séries
 * Responsable(s) :
 * - NOM Prénom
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
 * L'historique couvre {@link #HISTORY_DAYS} jours : la dernière case
 * ({@code HISTORY_DAYS - 1}) correspond à aujourd'hui.
 */
public class Habit {

    /** Nombre de jours d'historique conservés (suffisant pour la statistique « mois »). */
    public static final int HISTORY_DAYS = 30;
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
    private boolean[] history = new boolean[HISTORY_DAYS];
    /** Meilleure série connue avant la période d'historique (donnée fictive). */
    private int bestStreakRecord;

    public Habit() {
        Arrays.fill(days, true);
        startDate = DateUtils.todayAtMidnight();
    }

    /** Copie profonde : le formulaire de modification travaille sur une copie. */
    public Habit copy() {
        Habit h = new Habit();
        h.id = id;
        h.name = name;
        h.categoryIndex = categoryIndex;
        h.target = target;
        h.unitIndex = unitIndex;
        h.streakGoal = streakGoal;
        h.frequency = frequency;
        h.days = days.clone();
        h.startDate = startDate;
        h.reminderEnabled = reminderEnabled;
        h.reminderHour = reminderHour;
        h.reminderMinute = reminderMinute;
        h.history = history.clone();
        h.bestStreakRecord = bestStreakRecord;
        return h;
    }

    // ---------------------------------------------------------------------
    // Logique métier : planification, séries, taux de réalisation
    // ---------------------------------------------------------------------

    /** Index du jour de la semaine (0 = lundi) d'une date donnée. */
    public static int dayIndexOf(Calendar calendar) {
        // Calendar.SUNDAY = 1 ... Calendar.SATURDAY = 7  ->  lundi = 0 ... dimanche = 6
        return (calendar.get(Calendar.DAY_OF_WEEK) + 5) % DAYS_IN_WEEK;
    }

    /** Date (minuit) correspondant à une case de l'historique. */
    public static Calendar dateOfHistoryIndex(int index) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(DateUtils.todayAtMidnight());
        c.add(Calendar.DAY_OF_YEAR, index - (HISTORY_DAYS - 1));
        return c;
    }

    /** L'habitude est-elle prévue ce jour-là (fréquence + date de début) ? */
    public boolean isScheduledOn(Calendar day) {
        if (day.getTimeInMillis() < startDate) {
            return false;
        }
        return frequency == FREQUENCY_DAILY || days[dayIndexOf(day)];
    }

    public boolean isScheduledAtHistoryIndex(int index) {
        return isScheduledOn(dateOfHistoryIndex(index));
    }

    public boolean isScheduledToday() {
        return isScheduledAtHistoryIndex(HISTORY_DAYS - 1);
    }

    public boolean isDoneToday() {
        return history[HISTORY_DAYS - 1];
    }

    public void setDoneToday(boolean done) {
        history[HISTORY_DAYS - 1] = done;
    }

    public boolean isDoneAtHistoryIndex(int index) {
        return history[index];
    }

    /**
     * Série actuelle : nombre de jours prévus consécutifs réalisés en remontant
     * depuis aujourd'hui. Si aujourd'hui n'est pas encore coché, la série
     * n'est pas cassée (la journée n'est pas terminée).
     */
    public int getCurrentStreak() {
        int streak = 0;
        for (int i = HISTORY_DAYS - 1; i >= 0; i--) {
            if (!isScheduledAtHistoryIndex(i)) {
                continue; // jour non prévu : ne casse pas la série
            }
            if (history[i]) {
                streak++;
            } else if (i != HISTORY_DAYS - 1) {
                break;
            }
        }
        return streak;
    }

    /** Meilleure série : maximum entre l'historique connu et le record fictif. */
    public int getBestStreak() {
        int best = 0;
        int run = 0;
        for (int i = 0; i < HISTORY_DAYS; i++) {
            if (!isScheduledAtHistoryIndex(i)) {
                continue;
            }
            if (history[i]) {
                run++;
                best = Math.max(best, run);
            } else if (i != HISTORY_DAYS - 1) {
                run = 0;
            }
        }
        return Math.max(best, bestStreakRecord);
    }

    /** Nombre de jours prévus sur les {@code periodDays} derniers jours (aujourd'hui inclus). */
    public int countScheduledDays(int periodDays) {
        int count = 0;
        for (int i = HISTORY_DAYS - periodDays; i < HISTORY_DAYS; i++) {
            if (isScheduledAtHistoryIndex(i)) {
                count++;
            }
        }
        return count;
    }

    /** Nombre de jours prévus et réalisés sur les {@code periodDays} derniers jours. */
    public int countDoneDays(int periodDays) {
        int count = 0;
        for (int i = HISTORY_DAYS - periodDays; i < HISTORY_DAYS; i++) {
            if (history[i] && isScheduledAtHistoryIndex(i)) {
                count++;
            }
        }
        return count;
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

    public void setHistory(boolean[] history) { this.history = history.clone(); }

    public void setBestStreakRecord(int bestStreakRecord) { this.bestStreakRecord = bestStreakRecord; }
}
