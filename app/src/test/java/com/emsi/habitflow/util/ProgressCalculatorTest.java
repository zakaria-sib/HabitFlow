/*
 * Projet : HabitFlow
 * Fichier : ProgressCalculatorTest.java
 * Description : Tests unitaires (JVM) du calcul des séries, des jours prévus
 *               et des taux à partir d'une liste de dates de réalisation
 * Responsable(s) :
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.util;

import static org.junit.Assert.assertEquals;

import com.emsi.habitflow.model.Habit;

import org.junit.Test;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/**
 * « Aujourd'hui » est fixé au dimanche 6 décembre 2026 : les résultats ne
 * dépendent pas du jour où les tests sont lancés.
 */
public class ProgressCalculatorTest {

    private static Calendar today() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.DECEMBER, 6); // dimanche
        return c;
    }

    private static Calendar daysAgo(int days) {
        Calendar c = today();
        c.add(Calendar.DAY_OF_YEAR, -days);
        return c;
    }

    /** Dates « yyyy-MM-dd » situées n jours avant aujourd'hui. */
    private static Set<String> done(int... daysAgo) {
        Set<String> dates = new HashSet<>();
        for (int d : daysAgo) {
            dates.add(DateUtils.toDbDate(daysAgo(d)));
        }
        return dates;
    }

    private static Habit daily(int startedDaysAgo) {
        Habit h = new Habit();
        h.setFrequency(Habit.FREQUENCY_DAILY);
        h.setStartDate(daysAgo(startedDaysAgo).getTimeInMillis());
        return h;
    }

    /** Hebdomadaire : lundi, mercredi, vendredi. */
    private static Habit mondayWednesdayFriday() {
        Habit h = daily(60);
        h.setFrequency(Habit.FREQUENCY_WEEKLY);
        h.setDaysMask("1010100");
        return h;
    }

    @Test
    public void serieActuelle_aujourdhuiPasEncoreFait_neCassePasLaSerie() {
        assertEquals(5, ProgressCalculator.calculerSerieActuelle(daily(60), done(1, 2, 3, 4, 5), today()));
    }

    @Test
    public void serieActuelle_jourManque_arreteLaSerie() {
        // fait aujourd'hui et hier, manqué avant-hier
        assertEquals(2, ProgressCalculator.calculerSerieActuelle(daily(60), done(0, 1, 3, 4, 5), today()));
        assertEquals(1, ProgressCalculator.calculerSerieActuelle(daily(60), done(0), today()));
        assertEquals(0, ProgressCalculator.calculerSerieActuelle(daily(60), done(), today()));
    }

    @Test
    public void serieActuelle_hebdomadaire_joursNonPrevusIgnores() {
        // vendredi (J-2), mercredi (J-4), lundi (J-6) réalisés ; samedi, jeudi, mardi non prévus
        assertEquals(3, ProgressCalculator.calculerSerieActuelle(mondayWednesdayFriday(), done(2, 4, 6), today()));
    }

    @Test
    public void serieActuelle_neRemontePasAvantLaDateDeDebut() {
        // commencée il y a 2 jours : les réalisations plus anciennes ne comptent pas
        assertEquals(3, ProgressCalculator.calculerSerieActuelle(daily(2), done(0, 1, 2, 3, 4), today()));
    }

    @Test
    public void meilleureSerie_plusLonguePeriodeConsecutive() {
        Set<String> dates = done(20, 19, 18, 17, 16, 15, 14, 13, 12, 11, 3, 2, 1);
        assertEquals(10, ProgressCalculator.calculerMeilleureSerie(daily(30), dates, today()));
        assertEquals(0, ProgressCalculator.calculerMeilleureSerie(daily(30), done(), today()));
    }

    @Test
    public void joursPrevus_quotidienEtHebdomadaire() {
        assertEquals(7, ProgressCalculator.compterJoursPrevus(daily(60), today(), 7));
        assertEquals(30, ProgressCalculator.compterJoursPrevus(daily(60), today(), 30));
        assertEquals(3, ProgressCalculator.compterJoursPrevus(daily(2), today(), 7));
        assertEquals(3, ProgressCalculator.compterJoursPrevus(mondayWednesdayFriday(), today(), 7));
    }

    @Test
    public void joursFaits_neComptentQueLesJoursPrevus() {
        // J-1 (samedi) n'est pas prévu pour l'habitude lundi / mercredi / vendredi
        assertEquals(2, ProgressCalculator.compterJoursFaits(mondayWednesdayFriday(), done(1, 2, 4), today(), 7));
        // J-10 est hors de la période de 7 jours
        assertEquals(2, ProgressCalculator.compterJoursFaits(daily(60), done(0, 6, 10), today(), 7));
    }

    @Test
    public void taux_arrondiEtBornes() {
        assertEquals(75, ProgressCalculator.calculerTaux(3, 4));
        assertEquals(67, ProgressCalculator.calculerTaux(2, 3));
        assertEquals(0, ProgressCalculator.calculerTaux(0, 0));
        assertEquals(100, ProgressCalculator.calculerTaux(5, 4));
    }
}
