package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.OffreRequest;
import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Offre;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.TypeContrat;
import com.codevision.smartrecruit.repository.CompetenceRepository;
import com.codevision.smartrecruit.repository.OffreRepository;
import com.codevision.smartrecruit.repository.RecruteurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests de la user story AB#16 : publier une offre. */
class OffreServiceTest {

    private OffreRepository offres;
    private CompetenceRepository competences;
    private RecruteurRepository recruteurs;
    private OffreService service;

    @BeforeEach
    void preparer() {
        offres = mock(OffreRepository.class);
        competences = mock(CompetenceRepository.class);
        recruteurs = mock(RecruteurRepository.class);
        service = new OffreService(offres, competences, recruteurs);
        when(offres.save(any(Offre.class))).thenAnswer(i -> i.getArgument(0));
        when(competences.save(any(Competence.class))).thenAnswer(i -> i.getArgument(0));
    }

    private OffreRequest demande(Long recruteurId) {
        return new OffreRequest(" Développeur Java ", "Projet Spring Boot", "Casablanca",
                TypeContrat.CDI, 2, LocalDate.now().plusDays(30), List.of("Java", "Spring"), recruteurId);
    }

    @Test
    void publierEnregistreLOffreAvecSesCompetences() {
        when(recruteurs.findAll()).thenReturn(List.of(new Recruteur()));
        when(competences.findByNomIgnoreCase("Java")).thenReturn(Optional.of(new Competence("Java", "Langage")));
        when(competences.findByNomIgnoreCase("Spring")).thenReturn(Optional.empty());

        OffreResponse reponse = service.publier(demande(null));

        assertEquals("Développeur Java", reponse.titre());
        assertEquals(List.of("Java", "Spring"), reponse.competences());
        verify(competences).save(any(Competence.class));   // « Spring » n'existait pas : créée
        verify(offres).save(any(Offre.class));
    }

    @Test
    void publierRefuseUnRecruteurInconnu() {
        when(recruteurs.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.publier(demande(99L)));
        verify(offres, never()).save(any());
    }

    @Test
    void detailRenvoie404SiLOffreNExistePas() {
        when(offres.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.detail(5L));
    }
}
