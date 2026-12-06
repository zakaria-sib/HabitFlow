/*
 * Projet : HabitFlow
 * Fichier : HabitRepositoryTest.java
 * Description : Tests unitaires (JVM) du dépôt d'habitudes en mémoire et des
 *               données fictives
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.emsi.habitflow.model.Habit;

import org.junit.Test;

import java.util.List;

public class HabitRepositoryTest {

    @Test
    public void fakeData_containsSixHabitsWithThreeDoneToday() {
        List<Habit> habits = FakeData.createHabits();
        assertEquals(6, habits.size());
        int done = 0;
        for (Habit h : habits) {
            if (h.isDoneToday()) {
                done++;
            }
        }
        assertEquals(3, done);
    }

    @Test
    public void addUpdateDelete() {
        HabitRepository repo = HabitRepository.getInstance();
        int before = repo.count();

        Habit h = new Habit();
        h.setName("Test");
        repo.add(h);
        assertEquals(before + 1, repo.count());
        assertNotNull(repo.getById(h.getId()));

        Habit edited = repo.getById(h.getId()).copy();
        edited.setName("Test modifié");
        repo.update(edited);
        assertEquals("Test modifié", repo.getById(h.getId()).getName());

        repo.setDoneToday(h.getId(), true);
        assertEquals(true, repo.getById(h.getId()).isDoneToday());

        repo.delete(h.getId());
        assertNull(repo.getById(h.getId()));
        assertEquals(before, repo.count());
    }

    @Test
    public void demoAccount_canLogin() {
        UserRepository users = UserRepository.getInstance();
        assertNotNull(users.login("demo@emsi.ma", "123456"));
        assertNull(users.login("demo@emsi.ma", "mauvais"));
    }
}
