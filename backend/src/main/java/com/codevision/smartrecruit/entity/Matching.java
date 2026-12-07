package com.codevision.smartrecruit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Résultat du module IA : score de correspondance entre le CV et l'offre.
 * Aide à la décision, pas une décision automatique.
 */
@Entity
@Table(name = "matching")
@Getter
@Setter
@NoArgsConstructor
public class Matching {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Score en pourcentage (0 à 100). */
    private Double score;

    /** Compétences séparées par des virgules, ex. "Java, Spring Boot, SQL". */
    @Column(columnDefinition = "TEXT")
    private String competencesCorrespondantes;

    @Column(columnDefinition = "TEXT")
    private String competencesManquantes;

    private LocalDateTime dateCalcul;

    @OneToOne
    @JoinColumn(name = "candidature_id", nullable = false, unique = true)
    private Candidature candidature;

    @PrePersist
    protected void onCreate() {
        this.dateCalcul = LocalDateTime.now();
    }
}
