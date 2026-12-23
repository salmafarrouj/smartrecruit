package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.StatistiquesAdmin;
import com.codevision.smartrecruit.dto.StatistiquesRecruteur;
import com.codevision.smartrecruit.entity.*;
import com.codevision.smartrecruit.repository.CandidatureRepository;
import com.codevision.smartrecruit.repository.OffreRepository;
import com.codevision.smartrecruit.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests du sprint 6 : statistiques (AB#27, AB#29) et gestion des comptes (AB#28). */
class StatistiquesServiceTest {

    private OffreRepository offres;
    private CandidatureRepository candidatures;
    private UtilisateurRepository utilisateurs;
    private StatistiquesService service;

    @BeforeEach
    void preparer() {
        offres = mock(OffreRepository.class);
        candidatures = mock(CandidatureRepository.class);
        utilisateurs = mock(UtilisateurRepository.class);
        service = new StatistiquesService(offres, candidatures, utilisateurs);
        when(utilisateurs.save(any(Utilisateur.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static Offre offre(LocalDate limite) {
        Offre o = new Offre();
        o.setDateLimite(limite);
        return o;
    }

    private static Candidature candidature(double score, StatutCandidature statut) {
        Candidature c = new Candidature();
        c.setStatut(statut);
        Matching m = new Matching();
        m.setScore(score);
        c.setMatching(m);
        return c;
    }

    @Test
    void statistiquesDuRecruteur() {
        when(offres.findByRecruteurId(1L)).thenReturn(List.of(
                offre(LocalDate.now().plusDays(10)), offre(LocalDate.now().minusDays(1))));
        when(candidatures.findByOffreRecruteurId(1L)).thenReturn(List.of(
                candidature(100.0, StatutCandidature.EN_ATTENTE), candidature(50.0, StatutCandidature.ENTRETIEN)));

        StatistiquesRecruteur s = service.recruteur(1L);

        assertEquals(2, s.offres());
        assertEquals(1, s.offresActives());
        assertEquals(2, s.candidatures());
        assertEquals(1, s.enAttente());
        assertEquals(75.0, s.scoreMoyen());
    }

    @Test
    void sansCandidatureLeScoreMoyenEstVide() {
        when(offres.findByRecruteurId(1L)).thenReturn(List.of());
        when(candidatures.findByOffreRecruteurId(1L)).thenReturn(List.of());
        assertNull(service.recruteur(1L).scoreMoyen());
    }

    @Test
    void statistiquesDeLaPlateforme() {
        when(utilisateurs.countByRole(Role.CANDIDAT)).thenReturn(5L);
        when(utilisateurs.countByRole(Role.RECRUTEUR)).thenReturn(2L);
        when(offres.count()).thenReturn(4L);
        when(candidatures.count()).thenReturn(9L);
        Candidat inactif = new Candidat();
        inactif.setActif(false);
        when(utilisateurs.findAll()).thenReturn(List.of(new Candidat(), inactif));

        StatistiquesAdmin s = service.admin();

        assertEquals(5, s.candidats());
        assertEquals(2, s.recruteurs());
        assertEquals(4, s.offres());
        assertEquals(9, s.candidatures());
        assertEquals(1, s.comptesDesactives());
    }

    @Test
    void lAdministrateurDesactiveUnCompte() {
        Candidat c = new Candidat();
        c.setId(7L);
        c.setRole(Role.CANDIDAT);
        when(utilisateurs.findById(7L)).thenReturn(Optional.of(c));

        assertFalse(service.changerActif(1L, 7L, false).actif());
    }

    @Test
    void lAdministrateurNePeutPasSeDesactiverLuiMeme() {
        assertThrows(ResponseStatusException.class, () -> service.changerActif(1L, 1L, false));
        verify(utilisateurs, never()).save(any());
    }
}
