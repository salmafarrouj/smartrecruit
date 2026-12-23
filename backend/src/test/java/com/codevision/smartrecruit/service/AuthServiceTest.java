package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.AuthResponse;
import com.codevision.smartrecruit.dto.LoginRequest;
import com.codevision.smartrecruit.dto.RegisterRequest;
import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.entity.Entreprise;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.Role;
import com.codevision.smartrecruit.entity.Utilisateur;
import com.codevision.smartrecruit.repository.EntrepriseRepository;
import com.codevision.smartrecruit.repository.UtilisateurRepository;
import com.codevision.smartrecruit.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests de l'inscription et de la connexion (sprint 3 : AB#10, AB#11, AB#12). */
class AuthServiceTest {

    private UtilisateurRepository utilisateurs;
    private EntrepriseRepository entreprises;
    private JwtService jwtService;
    private final PasswordEncoder encodeur = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void preparer() {
        utilisateurs = mock(UtilisateurRepository.class);
        entreprises = mock(EntrepriseRepository.class);
        jwtService = mock(JwtService.class);
        service = new AuthService(utilisateurs, entreprises, encodeur, jwtService);
        when(utilisateurs.save(any(Utilisateur.class))).thenAnswer(i -> i.getArgument(0));
        when(entreprises.save(any(Entreprise.class))).thenAnswer(i -> i.getArgument(0));
        when(jwtService.generer(any(Utilisateur.class))).thenReturn("jeton");
    }

    private RegisterRequest inscription(Role role, String entreprise) {
        return new RegisterRequest(role, "Salma", "Farrouj", " Salma@Exemple.MA ", "motdepasse123", entreprise, null);
    }

    @Test
    void inscrireUnCandidatHacheLeMotDePasseEtRenvoieUnJeton() {
        AuthResponse reponse = service.inscrire(inscription(Role.CANDIDAT, null));

        ArgumentCaptor<Utilisateur> enregistre = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurs).save(enregistre.capture());
        Utilisateur u = enregistre.getValue();
        assertInstanceOf(Candidat.class, u);
        assertEquals("salma@exemple.ma", u.getEmail());             // email normalisé
        assertNotEquals("motdepasse123", u.getMotDePasse());        // jamais en clair
        assertTrue(encodeur.matches("motdepasse123", u.getMotDePasse()));
        assertEquals("jeton", reponse.token());
        assertEquals(Role.CANDIDAT, reponse.utilisateur().role());
    }

    @Test
    void inscrireUnRecruteurCreeSonEntreprise() {
        AuthResponse reponse = service.inscrire(inscription(Role.RECRUTEUR, "TechMaroc"));

        verify(entreprises).save(any(Entreprise.class));
        assertEquals("TechMaroc", reponse.utilisateur().entreprise());
        assertEquals(Role.RECRUTEUR, reponse.utilisateur().role());
    }

    @Test
    void inscrireUnRecruteurSansEntrepriseEstRefuse() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.inscrire(inscription(Role.RECRUTEUR, " ")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
        verify(utilisateurs, never()).save(any());
    }

    @Test
    void inscrireUnAdministrateurEstRefuse() {
        assertThrows(ResponseStatusException.class, () -> service.inscrire(inscription(Role.ADMIN, null)));
        verify(utilisateurs, never()).save(any());
    }

    @Test
    void inscrireAvecUnEmailDejaUtiliseEstRefuse() {
        when(utilisateurs.existsByEmail("salma@exemple.ma")).thenReturn(true);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.inscrire(inscription(Role.CANDIDAT, null)));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }

    @Test
    void seConnecterAvecLeBonMotDePasseRenvoieUnJeton() {
        Recruteur r = new Recruteur();
        r.setEmail("recruteur@demo.ma");
        r.setRole(Role.RECRUTEUR);
        r.setMotDePasse(encodeur.encode("demo"));
        when(utilisateurs.findByEmail("recruteur@demo.ma")).thenReturn(Optional.of(r));

        AuthResponse reponse = service.connecter(new LoginRequest("Recruteur@demo.ma", "demo"));

        assertEquals("jeton", reponse.token());
        assertEquals(Role.RECRUTEUR, reponse.utilisateur().role());
    }

    @Test
    void seConnecterAvecUnMauvaisMotDePasseEstRefuse() {
        Candidat c = new Candidat();
        c.setEmail("candidat@demo.ma");
        c.setRole(Role.CANDIDAT);
        c.setMotDePasse(encodeur.encode("demo"));
        when(utilisateurs.findByEmail("candidat@demo.ma")).thenReturn(Optional.of(c));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.connecter(new LoginRequest("candidat@demo.ma", "mauvais")));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
        verify(jwtService, never()).generer(any());
    }

    @Test
    void seConnecterAvecUnCompteDesactiveEstRefuse() {
        Candidat c = new Candidat();
        c.setEmail("candidat@demo.ma");
        c.setRole(Role.CANDIDAT);
        c.setMotDePasse(encodeur.encode("demo"));
        c.setActif(false);
        when(utilisateurs.findByEmail("candidat@demo.ma")).thenReturn(Optional.of(c));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.connecter(new LoginRequest("candidat@demo.ma", "demo")));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }
}
