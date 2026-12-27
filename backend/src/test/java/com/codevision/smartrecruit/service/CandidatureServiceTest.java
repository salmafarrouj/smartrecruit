package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.CandidatureRecueResponse;
import com.codevision.smartrecruit.dto.MaCandidatureResponse;
import com.codevision.smartrecruit.entity.*;
import com.codevision.smartrecruit.ia.IaClient;
import com.codevision.smartrecruit.ia.IaService;
import com.codevision.smartrecruit.repository.CandidatRepository;
import com.codevision.smartrecruit.repository.CandidatureRepository;
import com.codevision.smartrecruit.repository.OffreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests du sprint 5 : postuler (AB#22), candidatures reçues (AB#23), statut (AB#24) et recalcul du score. */
class CandidatureServiceTest {

    private CandidatureRepository candidatures;
    private CandidatRepository candidats;
    private OffreRepository offres;
    private CandidatureService service;
    private Recruteur nadia;
    private Offre offreJava;
    private Candidat yassine;

    @BeforeEach
    void preparer() {
        candidatures = mock(CandidatureRepository.class);
        candidats = mock(CandidatRepository.class);
        offres = mock(OffreRepository.class);
        service = new CandidatureService(candidatures, candidats, offres, new IaService(new IaClient("")));
        when(candidatures.save(any(Candidature.class))).thenAnswer(i -> {
            Candidature c = i.getArgument(0);
            c.setId(50L);
            return c;
        });

        nadia = new Recruteur();
        nadia.setId(1L);
        offreJava = new Offre();
        offreJava.setId(10L);
        offreJava.setTitre("Développeur Java");
        offreJava.setRecruteur(nadia);
        offreJava.setDateLimite(LocalDate.now().plusMonths(1));
        for (String c : List.of("Java", "Spring Boot", "SQL", "Docker")) {
            offreJava.getCompetencesRequises().add(new Competence(c, null));
        }

        yassine = new Candidat();
        yassine.setId(7L);
        yassine.setPrenom("Yassine");
        yassine.setNom("Amrani");
        yassine.getCompetences().add(new Competence("Java", null));
        yassine.getCompetences().add(new Competence("SQL", null));
        CV cv = new CV();
        cv.setCompetencesDetectees("Spring Boot, Git");   // compétences trouvées dans le CV
        yassine.setCv(cv);

        when(offres.findById(10L)).thenReturn(Optional.of(offreJava));
        when(candidats.findById(7L)).thenReturn(Optional.of(yassine));
    }

    private Candidature candidature(Long id, double score, StatutCandidature statut) {
        Candidature c = new Candidature();
        c.setId(id);
        c.setOffre(offreJava);
        c.setCandidat(yassine);
        c.setStatut(statut);
        Matching m = new Matching();
        m.setScore(score);
        c.setMatching(m);
        return c;
    }

    @Test
    void postulerCreeUneCandidatureEnAttenteAvecLeScore() {
        MaCandidatureResponse reponse = service.postuler(7L, 10L, "Motivé !");

        assertEquals(StatutCandidature.EN_ATTENTE, reponse.statut());
        verify(candidatures).save(argThat(c ->
                // profil (Java, SQL) + CV (Spring Boot) = 3 compétences sur 4
                c.getMatching().getScore() == 75.0
                        && c.getMatching().getCompetencesManquantes().equals("Docker")
                        && "Motivé !".equals(c.getLettreMotivation())));
    }

    @Test
    void postulerDeuxFoisEstRefuse() {
        when(candidatures.existsByCandidatIdAndOffreId(7L, 10L)).thenReturn(true);

        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.postuler(7L, 10L, null));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verify(candidatures, never()).save(any());
    }

    @Test
    void postulerAUneOffreExpireeEstRefuse() {
        offreJava.setDateLimite(LocalDate.now().minusDays(1));
        assertThrows(ResponseStatusException.class, () -> service.postuler(7L, 10L, null));
        verify(candidatures, never()).save(any());
    }

    @Test
    void lesCandidaturesRecuesSontClasseesParScore() {
        when(candidatures.findByOffreId(10L)).thenReturn(List.of(
                candidature(1L, 50.0, StatutCandidature.EN_ATTENTE),
                candidature(2L, 100.0, StatutCandidature.EN_ATTENTE),
                candidature(3L, 75.0, StatutCandidature.ENTRETIEN)));

        List<CandidatureRecueResponse> liste = service.candidaturesDeLOffre(1L, 10L);

        assertEquals(List.of(2L, 3L, 1L), liste.stream().map(CandidatureRecueResponse::id).toList());
        assertTrue(liste.get(0).aUnCv());
    }

    @Test
    void unAutreRecruteurNeVoitPasLesCandidatures() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.candidaturesDeLOffre(99L, 10L));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }

    @Test
    void changerLeStatutDUneCandidature() {
        when(candidatures.findById(1L)).thenReturn(Optional.of(candidature(1L, 75.0, StatutCandidature.EN_ATTENTE)));

        CandidatureRecueResponse reponse = service.changerStatut(1L, 1L, StatutCandidature.PRESELECTIONNEE);

        assertEquals(StatutCandidature.PRESELECTIONNEE, reponse.statut());
    }

    @Test
    void leScoreEstRecalculeApresLImportDUnCv() {
        // Cas vu en ligne : le candidat a postulé sans compétences (0 %), puis a importé son CV
        Candidat salma = new Candidat();
        salma.setId(8L);
        Offre offreSap = new Offre();
        offreSap.setId(11L);
        offreSap.setRecruteur(nadia);
        offreSap.getCompetencesRequises().add(new Competence("ABAP", null));
        offreSap.getCompetencesRequises().add(new Competence("Java", null));
        Candidature ancienne = new Candidature();
        ancienne.setId(60L);
        ancienne.setCandidat(salma);
        ancienne.setOffre(offreSap);
        Matching zero = new Matching();
        zero.setScore(0.0);
        zero.setCompetencesManquantes("ABAP, Java");
        ancienne.setMatching(zero);
        when(candidatures.findByCandidatId(8L)).thenReturn(List.of(ancienne));

        CV cv = new CV();
        cv.setCompetencesDetectees("Java, React, Docker");   // nouveau CV importé
        salma.setCv(cv);
        int nombre = service.recalculerScores(8L);

        assertEquals(1, nombre);
        assertSame(zero, ancienne.getMatching(), "le matching existant est mis à jour, pas remplacé");
        assertEquals(50.0, ancienne.getMatching().getScore());
        assertEquals("Java", ancienne.getMatching().getCompetencesCorrespondantes());
        assertEquals("ABAP", ancienne.getMatching().getCompetencesManquantes());
        assertNotNull(ancienne.getMatching().getDateCalcul());
        verify(candidatures).saveAll(List.of(ancienne));
    }

    @Test
    void recalculerSansCandidatureNeFaitRien() {
        when(candidatures.findByCandidatId(7L)).thenReturn(List.of());
        assertEquals(0, service.recalculerScores(7L));
    }
}
