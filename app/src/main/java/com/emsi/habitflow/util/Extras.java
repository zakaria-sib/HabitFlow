/*
 * Projet : HabitFlow
 * Fichier : Extras.java
 * Description : Constantes des clés d'extras échangées entre activités (Intent)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 */
package com.emsi.habitflow.util;

/**
 * Clés des données transmises avec putExtra() / getXxxExtra().
 * Les centraliser évite les fautes de frappe entre l'émetteur et le récepteur.
 */
public final class Extras {

    /** Nom de l'utilisateur (Login -> Main, Main -> Stats, Main -> Profile). */
    public static final String USERNAME = "username";
    /** E-mail (Register -> Login pour pré-remplir, Main -> Profile). */
    public static final String EMAIL = "email";

    /** Mode du formulaire d'habitude : {@link #MODE_ADD} ou {@link #MODE_EDIT}. */
    public static final String MODE = "mode";
    public static final String MODE_ADD = "add";
    public static final String MODE_EDIT = "edit";

    /**
     * Identifiant (long : colonne id / _id de SQLite) et nom de l'habitude
     * (Main -> Detail, Main/Detail -> AddHabit).
     */
    public static final String HABIT_ID = "habit_id";
    public static final String HABIT_NAME = "habit_name";

    /** Résultat renvoyé par AddHabitActivity (setResult). */
    public static final String HABIT_CATEGORY = "habit_category";
    public static final String HABIT_TARGET = "habit_target";
    public static final String HABIT_REMINDER = "habit_reminder";

    private Extras() {
    }
}
