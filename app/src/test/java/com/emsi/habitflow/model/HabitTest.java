/*
 * Projet : HabitFlow
 * Fichier : HabitTest.java
 * Description : Tests unitaires (JVM) des conversions du modèle Habit vers
 *               les valeurs stockées en base (codes, jours) et de la
 *               planification des jours prévus
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.model;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;

public class HabitTest {

    @Test
    public void joursEnBase_masqueAllerRetour() {
        Habit h = new Habit();
        h.setDays(new boolean[]{true, false, true, false, true, false, false});
        assertEquals("1010100", h.getDaysMask());
        Habit read = new Habit();
        read.setDaysMask("1010100");
        assertArrayEquals(h.getDays(), read.getDays());
    }

    @Test
    public void codesEnBase_indexEtValeurParDefaut() {
        assertEquals("SANTE", Habit.codeAt(Habit.CATEGORY_CODES, 0));
        assertEquals("AUTRE", Habit.codeAt(Habit.CATEGORY_CODES, 99));
        assertEquals(3, Habit.indexOfCode(Habit.UNIT_CODES, "PAS", 0));
        assertEquals(5, Habit.indexOfCode(Habit.CATEGORY_CODES, "INCONNU", 5));
        assertEquals("WEEKLY", Habit.codeAt(Habit.FREQUENCY_CODES, Habit.FREQUENCY_WEEKLY));
    }

    @Test
    public void planification_dateDeDebutEtJoursHebdomadaires() {
        Calendar monday = Calendar.getInstance();
        monday.clear();
        monday.set(2026, Calendar.DECEMBER, 7); // lundi
        Calendar tuesday = (Calendar) monday.clone();
        tuesday.add(Calendar.DAY_OF_YEAR, 1);

        Habit h = new Habit();
        h.setStartDate(monday.getTimeInMillis());
        h.setFrequency(Habit.FREQUENCY_WEEKLY);
        h.setDaysMask("1000000");
        assertTrue(h.isScheduledOn(monday));
        assertFalse(h.isScheduledOn(tuesday));

        Calendar sunday = (Calendar) monday.clone();
        sunday.add(Calendar.DAY_OF_YEAR, -1);
        h.setFrequency(Habit.FREQUENCY_DAILY);
        assertFalse(h.isScheduledOn(sunday)); // avant la date de début
    }

    @Test
    public void objectifUtilisateur_codes() {
        assertEquals("PRODUCTIVITE", User.goalCode(User.GOAL_PRODUCTIVITY));
        assertEquals(User.GOAL_WELLBEING, User.goalIndex("BIEN_ETRE"));
        assertEquals(User.GOAL_HEALTH, User.goalIndex("???"));
    }
}
