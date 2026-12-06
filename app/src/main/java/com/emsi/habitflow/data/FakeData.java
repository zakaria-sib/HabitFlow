/*
 * Projet : HabitFlow
 * Fichier : FakeData.java
 * Description : Données fictives du TP1 (habitudes et compte de démo)
 *               initialisées dans des tableaux Java
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.data;

import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.DateUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

/**
 * Jeu de données fictif. Chaque habitude est décrite « en colonnes » dans des
 * tableaux parallèles : l'élément i de chaque tableau décrit l'habitude i.
 * Cette classe disparaîtra quand la base de données (TP suivant) sera en place.
 */
final class FakeData {

    // --- Compte de démonstration ---------------------------------------------
    static final String DEMO_NAME = "Utilisateur Démo";
    static final String DEMO_EMAIL = "demo@emsi.ma";
    static final String DEMO_PASSWORD = "123456";

    // --- Habitudes (tableaux parallèles) --------------------------------------
    private static final String[] NAMES = {
            "Boire de l'eau", "Lecture", "Marche", "Méditation", "Révision des cours", "Sport"
    };
    /** Index dans R.array.habit_categories : 0 Santé, 1 Sport, 2 Études, 3 Bien-être, 4 Productivité, 5 Autre. */
    private static final int[] CATEGORIES = {0, 3, 1, 3, 2, 1};
    private static final int[] TARGETS = {8, 30, 8000, 10, 2, 45};
    /** Index dans R.array.habit_units : 0 verres, 1 minutes, 2 heures, 3 pas, 4 pages, 5 fois. */
    private static final int[] UNITS = {0, 1, 3, 1, 2, 1};
    private static final int[] STREAK_GOALS = {30, 21, 14, 21, 30, 12};
    private static final int[] FREQUENCIES = {
            Habit.FREQUENCY_DAILY, Habit.FREQUENCY_DAILY, Habit.FREQUENCY_DAILY,
            Habit.FREQUENCY_DAILY, Habit.FREQUENCY_WEEKLY, Habit.FREQUENCY_WEEKLY
    };
    /** Jours concernés (lundi ... dimanche), utilisés pour les habitudes hebdomadaires. */
    private static final boolean[][] DAYS = {
            {true, true, true, true, true, true, true},
            {true, true, true, true, true, true, true},
            {true, true, true, true, true, true, true},
            {true, true, true, true, true, true, true},
            {true, true, true, true, true, false, false},
            {true, false, true, false, false, true, false}
    };
    private static final boolean[] REMINDERS = {true, true, false, true, true, false};
    private static final int[] REMINDER_HOURS = {9, 21, 18, 7, 19, 17};
    private static final int[] REMINDER_MINUTES = {0, 30, 0, 15, 0, 30};
    /** Probabilité de réalisation d'un jour prévu (sert à générer l'historique). */
    private static final double[] SUCCESS_RATES = {0.92, 0.75, 0.80, 0.60, 0.85, 0.70};
    /** État « fait » du jour à l'ouverture de l'application (3 habitudes faites). */
    private static final boolean[] DONE_TODAY = {true, false, true, false, true, false};
    private static final int[] BEST_STREAK_RECORDS = {18, 12, 9, 7, 15, 6};
    /** Ancienneté (en jours) de chaque habitude. */
    private static final int[] STARTED_DAYS_AGO = {60, 45, 40, 20, 60, 35};

    private FakeData() {
    }

    static List<Habit> createHabits() {
        List<Habit> habits = new ArrayList<>();
        // Graine fixe : les mêmes données à chaque lancement (démonstration reproductible)
        Random random = new Random(2026);
        for (int i = 0; i < NAMES.length; i++) {
            Habit h = new Habit();
            h.setId(i + 1);
            h.setName(NAMES[i]);
            h.setCategoryIndex(CATEGORIES[i]);
            h.setTarget(TARGETS[i]);
            h.setUnitIndex(UNITS[i]);
            h.setStreakGoal(STREAK_GOALS[i]);
            h.setFrequency(FREQUENCIES[i]);
            h.setDays(DAYS[i]);
            h.setReminderEnabled(REMINDERS[i]);
            h.setReminderHour(REMINDER_HOURS[i]);
            h.setReminderMinute(REMINDER_MINUTES[i]);
            h.setBestStreakRecord(BEST_STREAK_RECORDS[i]);

            Calendar start = Calendar.getInstance();
            start.setTimeInMillis(DateUtils.todayAtMidnight());
            start.add(Calendar.DAY_OF_YEAR, -STARTED_DAYS_AGO[i]);
            h.setStartDate(start.getTimeInMillis());

            boolean[] history = new boolean[Habit.HISTORY_DAYS];
            for (int d = 0; d < Habit.HISTORY_DAYS - 1; d++) {
                history[d] = random.nextDouble() < SUCCESS_RATES[i];
            }
            // Les 3 derniers jours sont réussis pour afficher une série en cours
            history[Habit.HISTORY_DAYS - 2] = true;
            history[Habit.HISTORY_DAYS - 3] = true;
            history[Habit.HISTORY_DAYS - 4] = true;
            history[Habit.HISTORY_DAYS - 1] = DONE_TODAY[i];
            h.setHistory(history);
            habits.add(h);
        }
        return habits;
    }

    static List<User> createUsers() {
        List<User> users = new ArrayList<>();
        User demo = new User(DEMO_NAME, DEMO_EMAIL, DEMO_PASSWORD, User.GOAL_PRODUCTIVITY);
        demo.setDefaultReminder(8, 30);
        users.add(demo);
        return users;
    }
}
