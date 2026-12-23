package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.CandidatureRecueResponse;
import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.dto.StatistiquesRecruteur;
import com.codevision.smartrecruit.dto.StatutRequest;
import com.codevision.smartrecruit.security.JwtService;
import com.codevision.smartrecruit.service.CandidatureService;
import com.codevision.smartrecruit.service.OffreService;
import com.codevision.smartrecruit.service.StatistiquesService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Espace recruteur (réservé au rôle RECRUTEUR) : offres (AB#17), candidatures reçues (AB#23, AB#24) et statistiques (AB#27). */
@RestController
@RequestMapping("/api/recruteur")
public class RecruteurController {

    private final OffreService offreService;
    private final CandidatureService candidatureService;
    private final StatistiquesService statistiques;

    public RecruteurController(OffreService offreService, CandidatureService candidatureService,
                               StatistiquesService statistiques) {
        this.offreService = offreService;
        this.candidatureService = candidatureService;
        this.statistiques = statistiques;
    }

    @GetMapping("/offres")
    public List<OffreResponse> mesOffres(@AuthenticationPrincipal Jwt jwt) {
        return offreService.mesOffres(JwtService.idUtilisateur(jwt));
    }

    /** AB#23 : candidatures reçues pour une offre, classées par score de matching. */
    @GetMapping("/offres/{id}/candidatures")
    public List<CandidatureRecueResponse> candidatures(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return candidatureService.candidaturesDeLOffre(JwtService.idUtilisateur(jwt), id);
    }

    /** AB#24 : changer le statut d'une candidature. */
    @PatchMapping("/candidatures/{id}/statut")
    public CandidatureRecueResponse changerStatut(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                  @Valid @RequestBody StatutRequest demande) {
        return candidatureService.changerStatut(JwtService.idUtilisateur(jwt), id, demande.statut());
    }

    /** CV PDF du candidat. */
    @GetMapping("/candidatures/{id}/cv")
    public ResponseEntity<byte[]> cv(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return Fichiers.pdf(candidatureService.cvDuCandidat(JwtService.idUtilisateur(jwt), id));
    }

    /** AB#27 : statistiques de mes offres. */
    @GetMapping("/statistiques")
    public StatistiquesRecruteur statistiques(@AuthenticationPrincipal Jwt jwt) {
        return statistiques.recruteur(JwtService.idUtilisateur(jwt));
    }
}
