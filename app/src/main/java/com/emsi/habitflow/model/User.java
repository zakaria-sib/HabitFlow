/*
 * Projet : HabitFlow
 * Fichier : User.java
 * Description : Modèle d'un compte utilisateur (identité, objectif principal,
 *               heure de rappel par défaut, option notifications)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.model;

/**
 * Compte utilisateur, lu depuis la table {@code utilisateur}.
 * L'objectif principal est un index dans {@code R.array.user_goals}
 * (Santé, Productivité, Bien-être), stocké en base sous forme de code.
 * <p>
 * Le mot de passe ne figure pas dans le modèle : la base ne conserve que son
 * empreinte salée (voir PasswordUtils), utilisée seulement à la connexion.
 */
public class User {

    public static final int GOAL_HEALTH = 0;
    public static final int GOAL_PRODUCTIVITY = 1;
    public static final int GOAL_WELLBEING = 2;

    /** Codes stockés dans la colonne objectif_principal (même ordre que R.array.user_goals). */
    public static final String[] GOAL_CODES = {"SANTE", "PRODUCTIVITE", "BIEN_ETRE"};

    private final long id;
    private final String name;
    private final String email;
    private final int goal;
    private int defaultReminderHour = 8;
    private int defaultReminderMinute = 0;
    private boolean notificationsEnabled = true;

    public User(long id, String name, String email, int goal) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.goal = goal;
    }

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

    public long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public int getGoal() { return goal; }

    public int getDefaultReminderHour() { return defaultReminderHour; }
    public int getDefaultReminderMinute() { return defaultReminderMinute; }

    public void setDefaultReminder(int hour, int minute) {
        this.defaultReminderHour = hour;
        this.defaultReminderMinute = minute;
    }

    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(boolean notificationsEnabled) { this.notificationsEnabled = notificationsEnabled; }
}
