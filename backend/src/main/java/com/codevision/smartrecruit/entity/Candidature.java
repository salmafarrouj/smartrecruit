package com.codevision.smartrecruit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "candidature",
        uniqueConstraints = @UniqueConstraint(columnNames = {"candidat_id", "offre_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime datePostulation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutCandidature statut = StatutCandidature.EN_ATTENTE;

    @Column(columnDefinition = "TEXT")
    private String lettreMotivation;

    @ManyToOne(optional = false)
    @JoinColumn(name = "candidat_id")
    private Candidat candidat;

    @ManyToOne(optional = false)
    @JoinColumn(name = "offre_id")
    private Offre offre;

    /** Composition : le score de matching appartient à la candidature. */
    @OneToOne(mappedBy = "candidature", cascade = CascadeType.ALL, orphanRemoval = true)
    private Matching matching;

    @PrePersist
    protected void onCreate() {
        this.datePostulation = LocalDateTime.now();
    }

    public void changerStatut(StatutCandidature nouveauStatut) {
        this.statut = nouveauStatut;
    }
}
