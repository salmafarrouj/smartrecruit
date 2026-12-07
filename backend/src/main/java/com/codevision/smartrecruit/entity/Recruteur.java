package com.codevision.smartrecruit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "recruteur")
@Getter
@Setter
@NoArgsConstructor
public class Recruteur extends Utilisateur {

    private String poste;
    private String telephone;

    @ManyToOne
    @JoinColumn(name = "entreprise_id")
    private Entreprise entreprise;

    @OneToMany(mappedBy = "recruteur")
    private List<Offre> offres = new ArrayList<>();
}
