package com.codevision.smartrecruit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "cv")
@Getter
@Setter
@NoArgsConstructor
public class CV {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nomFichier;
    private String cheminFichier;
    private LocalDateTime dateImport;

    /** Texte extrait du PDF par le module IA (sprint 7). */
    @Column(columnDefinition = "TEXT")
    private String texteExtrait;

    @OneToOne
    @JoinColumn(name = "candidat_id", nullable = false, unique = true)
    private Candidat candidat;

    @PrePersist
    protected void onCreate() {
        this.dateImport = LocalDateTime.now();
    }
}
