package com.codevision.smartrecruit.repository;

import com.codevision.smartrecruit.entity.Competence;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetenceRepository extends JpaRepository<Competence, Long> {

    Optional<Competence> findByNomIgnoreCase(String nom);
}
