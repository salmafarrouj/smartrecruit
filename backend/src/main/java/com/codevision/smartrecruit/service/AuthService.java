package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.AuthResponse;
import com.codevision.smartrecruit.dto.LoginRequest;
import com.codevision.smartrecruit.dto.RegisterRequest;
import com.codevision.smartrecruit.dto.UtilisateurResponse;
import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.entity.Entreprise;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.Role;
import com.codevision.smartrecruit.entity.Utilisateur;
import com.codevision.smartrecruit.repository.EntrepriseRepository;
import com.codevision.smartrecruit.repository.UtilisateurRepository;
import com.codevision.smartrecruit.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

/** Inscription (AB#10, AB#11) et connexion (AB#12) avec remise d'un jeton JWT. */
@Service
public class AuthService {

    private final UtilisateurRepository utilisateurs;
    private final EntrepriseRepository entreprises;
    private final PasswordEncoder encodeur;
    private final JwtService jwtService;

    public AuthService(UtilisateurRepository utilisateurs, EntrepriseRepository entreprises,
                       PasswordEncoder encodeur, JwtService jwtService) {
        this.utilisateurs = utilisateurs;
        this.entreprises = entreprises;
        this.encodeur = encodeur;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse inscrire(RegisterRequest demande) {
        String email = normaliser(demande.email());
        if (utilisateurs.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un compte existe déjà avec cet email");
        }

        Utilisateur utilisateur;
        if (demande.role() == Role.CANDIDAT) {
            utilisateur = new Candidat();
        } else if (demande.role() == Role.RECRUTEUR) {
            if (demande.entreprise() == null || demande.entreprise().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom de l'entreprise est obligatoire");
            }
            Entreprise entreprise = new Entreprise();
            entreprise.setNom(demande.entreprise().trim());
            Recruteur recruteur = new Recruteur();
            recruteur.setEntreprise(entreprises.save(entreprise));
            recruteur.setPoste(demande.poste());
            utilisateur = recruteur;
        } else {
            // Les comptes administrateur ne peuvent pas être créés depuis le site
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rôle non autorisé à l'inscription");
        }

        utilisateur.setPrenom(demande.prenom().trim());
        utilisateur.setNom(demande.nom().trim());
        utilisateur.setEmail(email);
        utilisateur.setMotDePasse(encodeur.encode(demande.motDePasse()));
        utilisateur.setRole(demande.role());
        return reponse(utilisateurs.save(utilisateur));
    }

    @Transactional(readOnly = true)
    public AuthResponse connecter(LoginRequest demande) {
        Utilisateur utilisateur = utilisateurs.findByEmail(normaliser(demande.email()))
                .filter(u -> encodeur.matches(demande.motDePasse(), u.getMotDePasse()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect"));
        if (!utilisateur.isActif()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce compte est désactivé");
        }
        return reponse(utilisateur);
    }

    private AuthResponse reponse(Utilisateur utilisateur) {
        return new AuthResponse(jwtService.generer(utilisateur), UtilisateurResponse.depuis(utilisateur));
    }

    static String normaliser(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
