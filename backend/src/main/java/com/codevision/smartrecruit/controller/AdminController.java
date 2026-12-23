package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.ActifRequest;
import com.codevision.smartrecruit.dto.StatistiquesAdmin;
import com.codevision.smartrecruit.dto.UtilisateurAdminResponse;
import com.codevision.smartrecruit.security.JwtService;
import com.codevision.smartrecruit.service.StatistiquesService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Administration (réservée au rôle ADMIN) : gestion des comptes (AB#28) et statistiques (AB#29). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final StatistiquesService statistiques;

    public AdminController(StatistiquesService statistiques) {
        this.statistiques = statistiques;
    }

    @GetMapping("/utilisateurs")
    public List<UtilisateurAdminResponse> utilisateurs() {
        return statistiques.utilisateurs();
    }

    @PatchMapping("/utilisateurs/{id}/actif")
    public UtilisateurAdminResponse changerActif(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                 @RequestBody ActifRequest demande) {
        return statistiques.changerActif(JwtService.idUtilisateur(jwt), id, demande.actif());
    }

    @GetMapping("/statistiques")
    public StatistiquesAdmin statistiques() {
        return statistiques.admin();
    }
}
