package com.codevision.smartrecruit.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CandidatureTest {

    @Test
    void nouvelleCandidatureEstEnAttente() {
        assertEquals(StatutCandidature.EN_ATTENTE, new Candidature().getStatut());
    }

    @Test
    void changerStatutModifieLeStatut() {
        Candidature candidature = new Candidature();
        candidature.changerStatut(StatutCandidature.ENTRETIEN);
        assertEquals(StatutCandidature.ENTRETIEN, candidature.getStatut());
    }
}
