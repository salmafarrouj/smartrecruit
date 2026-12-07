package com.codevision.smartrecruit.repository;

import com.codevision.smartrecruit.entity.CV;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CVRepository extends JpaRepository<CV, Long> {

    Optional<CV> findByCandidatId(Long candidatId);
}
