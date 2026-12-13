package com.suivi.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidateurSaisieTest {

    @Test
    void accepteLesNombresAvecVirguleOuPoint() {
        assertEquals(12.5, ValidateurSaisie.longueur("12,5"), 1e-9);
        assertEquals(12.5, ValidateurSaisie.longueur(" 12.5 "), 1e-9);
        assertEquals(90.0, ValidateurSaisie.angleDegres("90"), 1e-9);
    }

    @Test
    void refuseLesChampsVidesOuNonNumeriques() {
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.longueur(""));
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.longueur("   "));
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.rayon("abc"));
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.angleDegres("12,3,4"));
    }

    @Test
    void refuseLesValeursHorsDomaine() {
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.longueur("-1"));
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.longueur("0"));
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.rayon("0"));
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.angleDegres("0"));
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.angleDegres("361"));
    }

    @Test
    void refuseLesValeursNonFinies() {
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.longueur("NaN"));
        assertThrows(IllegalArgumentException.class, () -> ValidateurSaisie.rayon("Infinity"));
    }
}
