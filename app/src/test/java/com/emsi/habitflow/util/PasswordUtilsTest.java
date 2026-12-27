/*
 * Projet : HabitFlow
 * Fichier : PasswordUtilsTest.java
 * Description : Tests unitaires (JVM) du hachage salé des mots de passe
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 */
package com.emsi.habitflow.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordUtilsTest {

    @Test
    public void hacher_vecteurConnuSha256() {
        // SHA-256("abc") (vecteur de test officiel), avec un sel vide
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                PasswordUtils.hacher("abc", ""));
    }

    @Test
    public void genererSel_aleatoireEtEnHexadecimal() {
        String sel1 = PasswordUtils.genererSel();
        String sel2 = PasswordUtils.genererSel();
        assertEquals(PasswordUtils.SALT_BYTES * 2, sel1.length());
        assertTrue(sel1.matches("[0-9a-f]+"));
        assertNotEquals(sel1, sel2);
    }

    @Test
    public void hacher_memeMotDePasseSelsDifferents_empreintesDifferentes() {
        String hash1 = PasswordUtils.hacher("123456", PasswordUtils.genererSel());
        String hash2 = PasswordUtils.hacher("123456", PasswordUtils.genererSel());
        assertEquals(64, hash1.length());
        assertNotEquals(hash1, hash2);
        assertNotEquals("123456", hash1); // jamais le mot de passe en clair
    }

    @Test
    public void verifier_bonEtMauvaisMotDePasse() {
        String sel = PasswordUtils.genererSel();
        String hash = PasswordUtils.hacher("123456", sel);
        assertTrue(PasswordUtils.verifier("123456", sel, hash));
        assertFalse(PasswordUtils.verifier("1234567", sel, hash));
        assertFalse(PasswordUtils.verifier("123456", PasswordUtils.genererSel(), hash));
        assertFalse(PasswordUtils.verifier(null, sel, hash));
    }
}
