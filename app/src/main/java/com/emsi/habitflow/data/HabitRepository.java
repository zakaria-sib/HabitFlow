/*
 * Projet : HabitFlow
 * Fichier : HabitRepository.java
 * Description : Source unique des habitudes (stockage en mémoire pour le TP1,
 *               à remplacer par une base de données au TP suivant)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.data;

import androidx.annotation.Nullable;

import com.emsi.habitflow.model.Habit;

import java.util.ArrayList;
import java.util.List;

/**
 * Dépôt des habitudes (patron Repository + Singleton).
 * <p>
 * Les écrans ne manipulent jamais la liste directement : ils passent par ces
 * méthodes. Pour brancher une base de données (Room / SQLite), il suffira de
 * réécrire l'intérieur de cette classe sans toucher aux activités.
 */
public final class HabitRepository {

    private static HabitRepository instance;

    private final List<Habit> habits;
    private int nextId;

    private HabitRepository() {
        habits = FakeData.createHabits();
        nextId = habits.size() + 1;
    }

    public static synchronized HabitRepository getInstance() {
        if (instance == null) {
            instance = new HabitRepository();
        }
        return instance;
    }

    /** Copie de la liste : l'appelant ne peut pas modifier le stockage par erreur. */
    public List<Habit> getAll() {
        return new ArrayList<>(habits);
    }

    @Nullable
    public Habit getById(int id) {
        for (Habit h : habits) {
            if (h.getId() == id) {
                return h;
            }
        }
        return null;
    }

    /** Ajoute une habitude et lui attribue un identifiant. */
    public Habit add(Habit habit) {
        habit.setId(nextId++);
        habits.add(habit);
        return habit;
    }

    /** Remplace l'habitude ayant le même identifiant. */
    public void update(Habit habit) {
        for (int i = 0; i < habits.size(); i++) {
            if (habits.get(i).getId() == habit.getId()) {
                habits.set(i, habit);
                return;
            }
        }
    }

    public void delete(int id) {
        Habit h = getById(id);
        if (h != null) {
            habits.remove(h);
        }
    }

    public void setDoneToday(int id, boolean done) {
        Habit h = getById(id);
        if (h != null) {
            h.setDoneToday(done);
        }
    }

    public int countDoneToday() {
        int count = 0;
        for (Habit h : habits) {
            if (h.isDoneToday()) {
                count++;
            }
        }
        return count;
    }

    public int count() {
        return habits.size();
    }
}
