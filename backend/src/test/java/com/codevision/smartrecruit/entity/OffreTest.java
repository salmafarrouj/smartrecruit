package com.codevision.smartrecruit.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests unitaires exécutés automatiquement par la CI (GitHub Actions). */
class OffreTest {

    @Test
    void offreAvecDateLimitePasseeEstExpiree() {
        Offre offre = new Offre();
        offre.setDateLimite(LocalDate.now().minusDays(1));
        assertTrue(offre.estExpiree());
    }

    @Test
    void offreAvecDateLimiteFutureNestPasExpiree() {
        Offre offre = new Offre();
        offre.setDateLimite(LocalDate.now().plusDays(10));
        assertFalse(offre.estExpiree());
    }

    @Test
    void offreSansDateLimiteNestPasExpiree() {
        assertFalse(new Offre().estExpiree());
    }
}
