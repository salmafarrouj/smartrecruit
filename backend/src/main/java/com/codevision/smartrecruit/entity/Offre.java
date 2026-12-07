package com.codevision.smartrecruit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "offre")
@Getter
@Setter
@NoArgsConstructor
public class Offre {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Integer experienceRequise;
    private String localisation;

    @Enumerated(EnumType.STRING)
    private TypeContrat typeContrat;

    private LocalDate datePublication;
    private LocalDate dateLimite;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recruteur_id")
    private Recruteur recruteur;

    @ManyToMany
    @JoinTable(name = "offre_competence",
            joinColumns = @JoinColumn(name = "offre_id"),
            inverseJoinColumns = @JoinColumn(name = "competence_id"))
    private Set<Competence> competencesRequises = new HashSet<>();

    @OneToMany(mappedBy = "offre")
    private List<Candidature> candidatures = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.datePublication == null) {
            this.datePublication = LocalDate.now();
        }
    }

    public boolean estExpiree() {
        return dateLimite != null && dateLimite.isBefore(LocalDate.now());
    }
}
