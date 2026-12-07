package com.codevision.smartrecruit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "competence")
@Getter
@Setter
@NoArgsConstructor
public class Competence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nom;

    /** Ex. : Langage, Framework, Base de données, Soft skill... */
    private String categorie;

    public Competence(String nom, String categorie) {
        this.nom = nom;
        this.categorie = categorie;
    }
}
