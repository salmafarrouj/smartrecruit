package com.codevision.smartrecruit.repository;

import com.codevision.smartrecruit.entity.Candidature;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidatureRepository extends JpaRepository<Candidature, Long> {

    boolean existsByCandidatIdAndOffreId(Long candidatId, Long offreId);

    List<Candidature> findByCandidatId(Long candidatId);

    List<Candidature> findByOffreId(Long offreId);

    /** Toutes les candidatures reçues sur les offres d'un recruteur (statistiques). */
    List<Candidature> findByOffreRecruteurId(Long recruteurId);
}
