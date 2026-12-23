package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.OffreRequest;
import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.entity.Candidature;
import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Entreprise;
import com.codevision.smartrecruit.entity.Offre;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.TypeContrat;
import com.codevision.smartrecruit.repository.CompetenceRepository;
import com.codevision.smartrecruit.repository.OffreRepository;
import com.codevision.smartrecruit.repository.RecruteurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests du sprint 4 : gestion des offres par le recruteur (AB#17) et recherche (AB#18). */
class OffreGestionTest {

    private OffreRepository offres;
    private CompetenceRepository competences;
    private OffreService service;
    private Recruteur nadia;
    private Recruteur karim;

    @BeforeEach
    void preparer() {
        offres = mock(OffreRepository.class);
        competences = mock(CompetenceRepository.class);
        service = new OffreService(offres, competences, mock(RecruteurRepository.class));
        when(offres.save(any(Offre.class))).thenAnswer(i -> i.getArgument(0));
        when(competences.findByNomIgnoreCase(any())).thenReturn(Optional.empty());
        when(competences.save(any(Competence.class))).thenAnswer(i -> i.getArgument(0));
        nadia = recruteur(1L, "TechMaroc");
        karim = recruteur(2L, "CloudNord");
    }

    private static Recruteur recruteur(Long id, String entreprise) {
        Entreprise e = new Entreprise();
        e.setNom(entreprise);
        Recruteur r = new Recruteur();
        r.setId(id);
        r.setEntreprise(e);
        return r;
    }

    private static Offre offre(Long id, String titre, String ville, TypeContrat contrat, Recruteur recruteur,
                               LocalDate dateLimite, String... competences) {
        Offre o = new Offre();
        o.setId(id);
        o.setTitre(titre);
        o.setDescription("Description de " + titre);
        o.setLocalisation(ville);
        o.setTypeContrat(contrat);
        o.setRecruteur(recruteur);
        o.setDateLimite(dateLimite);
        for (String c : competences) {
            o.getCompetencesRequises().add(new Competence(c, null));
        }
        return o;
    }

    private void base(Offre... liste) {
        when(offres.findAll(any(Sort.class))).thenReturn(List.of(liste));
    }

    private final LocalDate dansUnMois = LocalDate.now().plusMonths(1);

    private OffreRequest demande() {
        return new OffreRequest("Développeur React", "Front-end", "Rabat", TypeContrat.CDD, 1,
                dansUnMois, List.of("React", "TypeScript"), null);
    }

    // ---------- AB#18 : recherche et filtres

    @Test
    void rechercherParCompetenceEtParEntreprise() {
        base(offre(1L, "Développeur Java", "Casablanca", TypeContrat.CDI, nadia, dansUnMois, "Java", "Spring Boot"),
             offre(2L, "Ingénieur DevOps", "Rabat", TypeContrat.CDI, karim, dansUnMois, "Docker"));

        assertEquals(List.of(1L), service.rechercher("spring", null, null).stream().map(OffreResponse::id).toList());
        assertEquals(List.of(2L), service.rechercher("cloudnord", null, null).stream().map(OffreResponse::id).toList());
    }

    @Test
    void rechercherParVilleEtParContrat() {
        base(offre(1L, "Java", "Casablanca", TypeContrat.CDI, nadia, dansUnMois, "Java"),
             offre(2L, "Stage Java", "Casablanca", TypeContrat.STAGE, nadia, dansUnMois, "Java"),
             offre(3L, "Java Rabat", "Rabat", TypeContrat.CDI, karim, dansUnMois, "Java"));

        List<OffreResponse> resultat = service.rechercher(null, "casablanca", TypeContrat.CDI);
        assertEquals(List.of(1L), resultat.stream().map(OffreResponse::id).toList());
    }

    @Test
    void lesOffresExpireesNeSontPasListees() {
        base(offre(1L, "Active", "Casablanca", TypeContrat.CDI, nadia, dansUnMois, "Java"),
             offre(2L, "Expirée", "Casablanca", TypeContrat.CDI, nadia, LocalDate.now().minusDays(1), "Java"));

        assertEquals(List.of(1L), service.lister().stream().map(OffreResponse::id).toList());
    }

    // ---------- AB#17 : gestion de ses offres

    @Test
    void mesOffresRenvoieLesOffresDuRecruteur() {
        when(offres.findByRecruteurId(1L)).thenReturn(List.of(
                offre(4L, "A", "Casablanca", TypeContrat.CDI, nadia, dansUnMois, "Java"),
                offre(9L, "B", "Casablanca", TypeContrat.CDI, nadia, dansUnMois, "Java")));

        assertEquals(List.of(9L, 4L), service.mesOffres(1L).stream().map(OffreResponse::id).toList());
    }

    @Test
    void modifierSonOffreRemplaceLesInformationsEtLesCompetences() {
        Offre existante = offre(5L, "Ancien titre", "Casablanca", TypeContrat.CDI, nadia, dansUnMois, "Java");
        when(offres.findById(5L)).thenReturn(Optional.of(existante));

        OffreResponse reponse = service.modifier(5L, demande(), 1L);

        assertEquals("Développeur React", reponse.titre());
        assertEquals("Rabat", reponse.localisation());
        assertEquals(List.of("React", "TypeScript"), reponse.competences());
    }

    @Test
    void modifierLOffreDUnAutreRecruteurEstRefuse() {
        when(offres.findById(5L)).thenReturn(Optional.of(
                offre(5L, "Offre de Karim", "Rabat", TypeContrat.CDI, karim, dansUnMois, "Docker")));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.modifier(5L, demande(), 1L));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
        verify(offres, never()).save(any());
    }

    @Test
    void supprimerSonOffreSansCandidature() {
        Offre o = offre(6L, "À supprimer", "Casablanca", TypeContrat.CDI, nadia, dansUnMois, "Java");
        when(offres.findById(6L)).thenReturn(Optional.of(o));

        service.supprimer(6L, 1L);

        verify(offres).delete(o);
    }

    @Test
    void supprimerUneOffreAvecDesCandidaturesEstRefuse() {
        Offre o = offre(7L, "Avec candidatures", "Casablanca", TypeContrat.CDI, nadia, dansUnMois, "Java");
        o.getCandidatures().add(new Candidature());
        when(offres.findById(7L)).thenReturn(Optional.of(o));

        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.supprimer(7L, 1L));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verify(offres, never()).delete(any());
    }
}
