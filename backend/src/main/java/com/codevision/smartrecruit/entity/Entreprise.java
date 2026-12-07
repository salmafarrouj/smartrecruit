package com.codevision.smartrecruit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "entreprise")
@Getter
@Setter
@NoArgsConstructor
public class Entreprise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    private String secteur;
    private String adresse;
    private String siteWeb;

    @Column(columnDefinition = "TEXT")
    private String description;

    @OneToMany(mappedBy = "entreprise")
    private List<Recruteur> recruteurs = new ArrayList<>();
}
