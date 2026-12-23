package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.OffreRequest;
import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.service.OffreService;
import com.codevision.smartrecruit.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** API des offres : GET /api/offres, GET /api/offres/{id}, POST /api/offres. */
@RestController
@RequestMapping("/api/offres")
public class OffreController {

    private final OffreService offreService;

    public OffreController(OffreService offreService) {
        this.offreService = offreService;
    }

    @GetMapping
    public List<OffreResponse> lister() {
        return offreService.lister();
    }

    @GetMapping("/{id}")
    public OffreResponse detail(@PathVariable Long id) {
        return offreService.detail(id);
    }

    /** Réservé aux recruteurs : l'offre est rattachée au recruteur connecté (lu dans son jeton). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OffreResponse publier(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody OffreRequest demande) {
        return offreService.publier(demande, JwtService.idUtilisateur(jwt));
    }
}
