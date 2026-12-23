package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.security.JwtService;
import com.codevision.smartrecruit.service.OffreService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Espace recruteur (réservé au rôle RECRUTEUR) : GET /api/recruteur/offres (AB#17). */
@RestController
@RequestMapping("/api/recruteur")
public class RecruteurController {

    private final OffreService offreService;

    public RecruteurController(OffreService offreService) {
        this.offreService = offreService;
    }

    @GetMapping("/offres")
    public List<OffreResponse> mesOffres(@AuthenticationPrincipal Jwt jwt) {
        return offreService.mesOffres(JwtService.idUtilisateur(jwt));
    }
}
