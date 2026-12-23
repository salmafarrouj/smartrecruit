package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.ProfilUpdateRequest;
import com.codevision.smartrecruit.dto.UtilisateurResponse;
import com.codevision.smartrecruit.security.JwtService;
import com.codevision.smartrecruit.service.ProfilService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** GET et PUT /api/profil : le profil de l'utilisateur connecté (identifié par son jeton). */
@RestController
@RequestMapping("/api/profil")
public class ProfilController {

    private final ProfilService profilService;

    public ProfilController(ProfilService profilService) {
        this.profilService = profilService;
    }

    @GetMapping
    public UtilisateurResponse lire(@AuthenticationPrincipal Jwt jwt) {
        return profilService.lire(JwtService.idUtilisateur(jwt));
    }

    @PutMapping
    public UtilisateurResponse modifier(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfilUpdateRequest demande) {
        return profilService.modifier(JwtService.idUtilisateur(jwt), demande);
    }
}
