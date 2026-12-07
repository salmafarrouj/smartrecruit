package com.codevision.smartrecruit.repository;

import com.codevision.smartrecruit.entity.Matching;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchingRepository extends JpaRepository<Matching, Long> {

    Optional<Matching> findByCandidatureId(Long candidatureId);
}
