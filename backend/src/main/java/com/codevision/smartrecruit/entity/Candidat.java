package com.codevision.smartrecruit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "candidat")
@Getter
@Setter
@NoArgsConstructor
public class Candidat extends Utilisateur {

    private String telephone;
    private String ville;
    private String niveauEtude;
    private String formation;
    private Integer anneesExperience;

    /** Composition : le CV appartient au candidat. */
    @OneToOne(mappedBy = "candidat", cascade = CascadeType.ALL, orphanRemoval = true)
    private CV cv;

    @ManyToMany
    @JoinTable(name = "candidat_competence",
            joinColumns = @JoinColumn(name = "candidat_id"),
            inverseJoinColumns = @JoinColumn(name = "competence_id"))
    private Set<Competence> competences = new HashSet<>();

    @OneToMany(mappedBy = "candidat")
    private List<Candidature> candidatures = new ArrayList<>();
}
