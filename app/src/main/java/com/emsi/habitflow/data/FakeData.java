/*
 * Projet : HabitFlow
 * Fichier : FakeData.java
 * Description : Données initiales (compte de démo, habitudes et historique de
 *               réalisations) insérées une seule fois dans la base SQLite par
 *               DatabaseHelper.onCreate()
 * Responsable(s) :
 * - NOM Prénom
 */
package com.emsi.habitflow.data;

import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Jeu de données de démonstration du TP1. Chaque habitude est décrite « en
 * colonnes » dans des tableaux parallèles : l'élément i de chaque tableau
 * décrit l'habitude i.
 * <p>
 * Depuis le passage à SQLite, aucun écran n'utilise cette classe : elle sert
 * uniquement de source au remplissage initial de la base
 * ({@link DatabaseHelper#onCreate}), exécuté au tout premier lancement.
 */
final class FakeData {

    // --- Compte de démonstration ---------------------------------------------
    static final String DEMO_NAME = "Utilisateur Démo";
    static final String DEMO_EMAIL = "demo@emsi.ma";
    static final String DEMO_PASSWORD = "123456";
    static final int DEMO_GOAL = User.GOAL_PRODUCTIVITY;
    static final String DEMO_REMINDER = "08:30";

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
    /** Pourcentage de jours prévus réalisés dans l'historique généré. */
    private static final int[] SUCCESS_PERCENT = {92, 75, 80, 60, 85, 70};
    /** État « fait » du jour au premier lancement (3 habitudes faites). */
    private static final boolean[] DONE_TODAY = {true, false, true, false, true, false};
    /** Ancienneté (en jours) de chaque habitude. */
    private static final int[] STARTED_DAYS_AGO = {60, 45, 40, 20, 60, 35};

    /** Nombre de jours d'historique de réalisations générés (aujourd'hui inclus). */
    static final int HISTORY_DAYS = 30;
    /** Les derniers jours prévus avant aujourd'hui sont réussis : une série est en cours. */
    private static final int RECENT_DAYS_DONE = 3;

    private FakeData() {
    }

    static int habitCount() {
        return NAMES.length;
    }

    /** Habitude n° {@code i} (sans identifiant : c'est la base qui l'attribue). */
    static Habit habit(int i) {
        Habit h = new Habit();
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
        h.setStartDate(DateUtils.daysAgo(STARTED_DAYS_AGO[i]).getTimeInMillis());
        return h;
    }

    /**
     * L'habitude {@code i} était-elle réalisée il y a {@code daysAgo} jours ?
     * Formule déterministe (aucun Random) : le même historique, relatif à la
     * date du jour, est produit à chaque installation. Le résultat n'a de sens
     * que pour un jour prévu ; l'appelant vérifie la planification.
     */
    static boolean isDone(int i, int daysAgo) {
        if (daysAgo == 0) {
            return DONE_TODAY[i];
        }
        if (daysAgo <= RECENT_DAYS_DONE) {
            return true;
        }
        return (daysAgo * 37 + i * 53) % 100 < SUCCESS_PERCENT[i];
    }

    // -------------------------------------------------------------------------
    // Ancienne source en mémoire du TP1 (retirée quand tous les écrans
    // liront la base de données)
    // -------------------------------------------------------------------------

    static List<Habit> createHabits() {
        List<Habit> habits = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++) {
            Habit h = habit(i);
            h.setId(i + 1);
            boolean[] history = new boolean[Habit.HISTORY_DAYS];
            for (int d = 0; d < Habit.HISTORY_DAYS; d++) {
                history[d] = isDone(i, Habit.HISTORY_DAYS - 1 - d);
            }
            h.setHistory(history);
            habits.add(h);
        }
        return habits;
    }

    static List<User> createUsers() {
        List<User> users = new ArrayList<>();
        User demo = new User(DEMO_NAME, DEMO_EMAIL, DEMO_PASSWORD, DEMO_GOAL);
        demo.setDefaultReminder(8, 30);
        users.add(demo);
        return users;
    }
}
