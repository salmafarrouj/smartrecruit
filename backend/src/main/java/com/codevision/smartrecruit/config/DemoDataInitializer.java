package com.codevision.smartrecruit.config;

import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.Role;
import com.codevision.smartrecruit.repository.UtilisateurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Crée le compte recruteur de démonstration au premier démarrage (base vide). */
@Configuration
public class DemoDataInitializer {

    @Bean
    CommandLineRunner creerRecruteurDemo(UtilisateurRepository utilisateurs, PasswordEncoder encodeur) {
        return args -> {
            if (utilisateurs.existsByEmail("recruteur@demo.ma")) {
                return;
            }
            Recruteur recruteur = new Recruteur();
            recruteur.setNom("Demo");
            recruteur.setPrenom("Recruteur");
            recruteur.setEmail("recruteur@demo.ma");
            recruteur.setMotDePasse(encodeur.encode("demo"));
            recruteur.setRole(Role.RECRUTEUR);
            recruteur.setPoste("Responsable RH");
            utilisateurs.save(recruteur);
        };
    }
}
