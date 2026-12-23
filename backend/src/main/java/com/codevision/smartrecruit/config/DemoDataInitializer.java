package com.codevision.smartrecruit.config;

import com.codevision.smartrecruit.entity.Administrateur;
import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Entreprise;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.Role;
import com.codevision.smartrecruit.entity.Utilisateur;
import com.codevision.smartrecruit.repository.CompetenceRepository;
import com.codevision.smartrecruit.repository.EntrepriseRepository;
import com.codevision.smartrecruit.repository.UtilisateurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

/**
 * Crée les trois comptes de démonstration (mot de passe « demo ») s'ils n'existent pas encore :
 * candidat@demo.ma, recruteur@demo.ma et admin@demo.ma.
 */
@Configuration
public class DemoDataInitializer {

    @Bean
    CommandLineRunner creerComptesDemo(UtilisateurRepository utilisateurs, EntrepriseRepository entreprises,
                                       CompetenceRepository competences, PasswordEncoder encodeur) {
        return args -> {
            if (!utilisateurs.existsByEmail("candidat@demo.ma")) {
                Candidat candidat = new Candidat();
                remplir(candidat, "Yassine", "Amrani", "candidat@demo.ma", Role.CANDIDAT, encodeur);
                candidat.setTelephone("06 12 34 56 78");
                candidat.setVille("Casablanca");
                candidat.setNiveauEtude("Bac+5");
                candidat.setFormation("Ingénieur informatique – EMSI");
                candidat.setAnneesExperience(1);
                for (String nom : List.of("Java", "Spring Boot", "SQL", "Git", "React")) {
                    candidat.getCompetences().add(competences.findByNomIgnoreCase(nom)
                            .orElseGet(() -> competences.save(new Competence(nom, null))));
                }
                utilisateurs.save(candidat);
            }

            if (!utilisateurs.existsByEmail("recruteur@demo.ma")) {
                Entreprise entreprise = new Entreprise();
                entreprise.setNom("TechMaroc");
                entreprise.setSecteur("Services informatiques");
                Recruteur recruteur = new Recruteur();
                remplir(recruteur, "Nadia", "Bennani", "recruteur@demo.ma", Role.RECRUTEUR, encodeur);
                recruteur.setPoste("Responsable RH");
                recruteur.setEntreprise(entreprises.save(entreprise));
                utilisateurs.save(recruteur);
            }

            if (!utilisateurs.existsByEmail("admin@demo.ma")) {
                Administrateur admin = new Administrateur();
                remplir(admin, "Admin", "SmartRecruit", "admin@demo.ma", Role.ADMIN, encodeur);
                utilisateurs.save(admin);
            }
        };
    }

    private static void remplir(Utilisateur u, String prenom, String nom, String email, Role role, PasswordEncoder encodeur) {
        u.setPrenom(prenom);
        u.setNom(nom);
        u.setEmail(email);
        u.setRole(role);
        u.setMotDePasse(encodeur.encode("demo"));
    }
}
