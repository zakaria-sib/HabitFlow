/*
 * Projet : HabitFlow
 * Fichier : User.java
 * Description : Modèle d'un compte utilisateur (identité, objectif principal,
 *               heure de rappel par défaut)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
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
