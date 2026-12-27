/*
 * Projet : HabitFlow
 * Fichier : DateUtilsTest.java
 * Description : Tests unitaires (JVM) des formats de stockage SQLite
 *               (yyyy-MM-dd et HH:mm)
 * Responsable(s) :
 * - ELJAATI Yahya
 */
package com.emsi.habitflow.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;

public class DateUtilsTest {

    @Test
    public void dateBase_formatTriableEtAllerRetour() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.MARCH, 5);
        assertEquals("2026-03-05", DateUtils.toDbDate(c));
        assertEquals(c.getTimeInMillis(), DateUtils.fromDbDate("2026-03-05"));
        // l'ordre alphabétique des chaînes suit l'ordre chronologique
        assertTrue("2026-03-05".compareTo("2026-12-01") < 0);
    }

    @Test
    public void heureBase_formatEtValeursInvalides() {
        int[] fallback = {8, 0};
        assertEquals("09:05", DateUtils.toDbTime(9, 5));
        assertArrayEquals(new int[]{21, 30}, DateUtils.fromDbTime("21:30", fallback));
        assertArrayEquals(fallback, DateUtils.fromDbTime(null, fallback));
        assertArrayEquals(fallback, DateUtils.fromDbTime("25:00", fallback));
        assertArrayEquals(fallback, DateUtils.fromDbTime("abc", fallback));
    }
}
