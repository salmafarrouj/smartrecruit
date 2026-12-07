package com.codevision.smartrecruit.repository;

import com.codevision.smartrecruit.entity.Offre;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OffreRepository extends JpaRepository<Offre, Long> {

    List<Offre> findByRecruteurId(Long recruteurId);

    List<Offre> findByTitreContainingIgnoreCase(String motCle);
}
