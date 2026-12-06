/*
 * Projet : HabitFlow
 * Fichier : HabitTest.java
 * Description : Tests unitaires (JVM) du calcul des séries, des jours prévus
 *               et des taux de réalisation d'une habitude
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.emsi.habitflow.util.DateUtils;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;

public class HabitTest {

    private static final int TODAY = Habit.HISTORY_DAYS - 1;

    /** Habitude quotidienne commencée il y a 60 jours. */
    private static Habit dailyHabit(boolean[] history) {
        Habit h = new Habit();
        h.setFrequency(Habit.FREQUENCY_DAILY);
        Calendar start = Calendar.getInstance();
        start.setTimeInMillis(DateUtils.todayAtMidnight());
        start.add(Calendar.DAY_OF_YEAR, -60);
        h.setStartDate(start.getTimeInMillis());
        h.setHistory(history);
        return h;
    }

    @Test
    public void currentStreak_todayNotDoneYet_doesNotBreakStreak() {
        boolean[] history = new boolean[Habit.HISTORY_DAYS];
        Arrays.fill(history, true);
        history[TODAY] = false;
        assertEquals(Habit.HISTORY_DAYS - 1, dailyHabit(history).getCurrentStreak());
    }

    @Test
    public void currentStreak_missedYesterday_restartsFromToday() {
        boolean[] history = new boolean[Habit.HISTORY_DAYS];
        Arrays.fill(history, true);
        history[TODAY - 1] = false;
        assertEquals(1, dailyHabit(history).getCurrentStreak());
        history[TODAY] = false;
        assertEquals(0, dailyHabit(history).getCurrentStreak());
    }

    @Test
    public void bestStreak_isMaxOfHistoryAndRecord() {
        boolean[] history = new boolean[Habit.HISTORY_DAYS];
        for (int i = 5; i < 15; i++) {
            history[i] = true; // série de 10 jours
        }
        Habit h = dailyHabit(history);
        assertEquals(10, h.getBestStreak());
        h.setBestStreakRecord(25);
        assertEquals(25, h.getBestStreak());
    }

    @Test
    public void weeklyHabit_isScheduledOnlyOnChosenDays() {
        Habit h = dailyHabit(new boolean[Habit.HISTORY_DAYS]);
        h.setFrequency(Habit.FREQUENCY_WEEKLY);
        // lundi, mercredi, vendredi
        h.setDays(new boolean[]{true, false, true, false, true, false, false});
        // 7 jours consécutifs contiennent exactement un lundi, un mercredi et un vendredi
        assertEquals(3, h.countScheduledDays(7));
    }

    @Test
    public void weeklyHabit_unscheduledDaysDoNotBreakStreak() {
        boolean[] everyDay = {true, true, true, true, true, true, true};
        boolean[] history = new boolean[Habit.HISTORY_DAYS];
        Habit h = dailyHabit(history);
        h.setFrequency(Habit.FREQUENCY_WEEKLY);
        h.setDays(everyDay);
        // Seul aujourd'hui est prévu (on ne garde que le jour courant)
        boolean[] onlyToday = new boolean[Habit.DAYS_IN_WEEK];
        onlyToday[Habit.dayIndexOf(Habit.dateOfHistoryIndex(TODAY))] = true;
        h.setDays(onlyToday);
        history[TODAY] = true;
        history[TODAY - 7] = true; // même jour la semaine précédente
        h.setHistory(history);
        assertEquals(2, h.getCurrentStreak());
    }

    @Test
    public void startDate_excludesEarlierDays() {
        Habit h = dailyHabit(new boolean[Habit.HISTORY_DAYS]);
        h.setStartDate(DateUtils.todayAtMidnight());
        assertEquals(1, h.countScheduledDays(7));
        assertTrue(h.isScheduledToday());
        assertFalse(h.isScheduledAtHistoryIndex(TODAY - 1));
    }

    @Test
    public void countDoneDays_onlyCountsScheduledDays() {
        boolean[] history = new boolean[Habit.HISTORY_DAYS];
        Arrays.fill(history, true);
        Habit h = dailyHabit(history);
        assertEquals(7, h.countDoneDays(7));
        assertEquals(30, h.countDoneDays(30));
    }

    @Test
    public void copy_isIndependent() {
        Habit h = dailyHabit(new boolean[Habit.HISTORY_DAYS]);
        h.setName("Lecture");
        Habit c = h.copy();
        c.setName("Sport");
        c.setDoneToday(true);
        assertEquals("Lecture", h.getName());
        assertFalse(h.isDoneToday());
    }
}
