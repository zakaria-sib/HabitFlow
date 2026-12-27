/*
 * Projet : HabitFlow
 * Fichier : HabitStats.java
 * Description : Résultat statistique d'une habitude sur une période (jours
 *               réalisés, jours prévus, taux, série actuelle)
 * Responsable(s) :
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.model;

/** Ligne du tableau de StatsActivity, produite par DatabaseHelper.calculerStatistiques(). */
public class HabitStats {

    private final long habitId;
    private final String name;
    private final int done;
    private final int planned;
    private final int rate;
    private final int currentStreak;

    public HabitStats(long habitId, String name, int done, int planned, int rate, int currentStreak) {
        this.habitId = habitId;
        this.name = name;
        this.done = done;
        this.planned = planned;
        this.rate = rate;
        this.currentStreak = currentStreak;
    }

    public long getHabitId() { return habitId; }
    public String getName() { return name; }
    public int getDone() { return done; }
    public int getPlanned() { return planned; }
    public int getRate() { return rate; }
    public int getCurrentStreak() { return currentStreak; }
}
