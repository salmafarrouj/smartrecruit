package com.codevision.smartrecruit.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "administrateur")
@NoArgsConstructor
public class Administrateur extends Utilisateur {
}
