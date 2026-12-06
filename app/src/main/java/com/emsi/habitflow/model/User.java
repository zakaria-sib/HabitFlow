/*
 * Projet : HabitFlow
 * Fichier : User.java
 * Description : Modèle d'un compte utilisateur (identité, objectif principal,
 *               heure de rappel par défaut)
 * Responsable(s) :
 * - NOM Prénom
 */
package com.emsi.habitflow.model;

/**
 * Compte utilisateur. L'objectif principal est un index dans
 * {@code R.array.user_goals} (Santé, Productivité, Bien-être).
 * <p>
 * Remarque : le mot de passe est conservé en clair uniquement parce que les
 * données sont fictives (TP1). La future couche base de données devra le hacher.
 */
public class User {

    public static final int GOAL_HEALTH = 0;
    public static final int GOAL_PRODUCTIVITY = 1;
    public static final int GOAL_WELLBEING = 2;

    /** Codes stockés dans la colonne objectif_principal (même ordre que R.array.user_goals). */
    public static final String[] GOAL_CODES = {"SANTE", "PRODUCTIVITE", "BIEN_ETRE"};

    public static String goalCode(int goal) {
        return goal >= 0 && goal < GOAL_CODES.length ? GOAL_CODES[goal] : GOAL_CODES[0];
    }

    public static int goalIndex(String code) {
        for (int i = 0; i < GOAL_CODES.length; i++) {
            if (GOAL_CODES[i].equals(code)) {
                return i;
            }
        }
        return GOAL_HEALTH;
    }

    private final String name;
    private final String email;
    private final String password;
    private final int goal;
    private int defaultReminderHour = 8;
    private int defaultReminderMinute = 0;

    public User(String name, String email, String password, int goal) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.goal = goal;
    }

    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public int getGoal() { return goal; }

    public int getDefaultReminderHour() { return defaultReminderHour; }
    public int getDefaultReminderMinute() { return defaultReminderMinute; }

    public void setDefaultReminder(int hour, int minute) {
        this.defaultReminderHour = hour;
        this.defaultReminderMinute = minute;
    }
}
