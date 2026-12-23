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

    /** Taille du fichier en octets (5 Mo maximum). */
    private Long taille;

    /** Contenu du PDF, enregistré dans la base (colonne bytea) pour être conservé sur Azure. */
    @Column(name = "contenu")
    private byte[] contenu;

    /** Texte extrait du PDF par le module IA (AB#31). */
    @Column(columnDefinition = "TEXT")
    private String texteExtrait;

    /** Compétences détectées dans le CV, séparées par des virgules (AB#31). */
    @Column(columnDefinition = "TEXT")
    private String competencesDetectees;

    /** Outil qui a analysé le CV : module IA Python ou analyse intégrée. */
    private String sourceAnalyse;

    @OneToOne
    @JoinColumn(name = "candidat_id", nullable = false, unique = true)
    private Candidat candidat;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.dateImport = LocalDateTime.now();
    }
}
