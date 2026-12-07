package com.codevision.smartrecruit.repository;

import com.codevision.smartrecruit.entity.Candidat;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidatRepository extends JpaRepository<Candidat, Long> {
}
