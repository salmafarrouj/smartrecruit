package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.CandidatureRequest;
import com.codevision.smartrecruit.dto.MaCandidatureResponse;
import com.codevision.smartrecruit.dto.OffreRequest;
import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.entity.TypeContrat;
import com.codevision.smartrecruit.service.CandidatureService;
import com.codevision.smartrecruit.service.OffreService;
import com.codevision.smartrecruit.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** API des offres : recherche, détail, publication, modification et suppression. */
@RestController
@RequestMapping("/api/offres")
public class OffreController {

    private final OffreService offreService;
    private final CandidatureService candidatureService;

    public OffreController(OffreService offreService, CandidatureService candidatureService) {
        this.offreService = offreService;
        this.candidatureService = candidatureService;
    }

    /** Recherche publique (AB#18) : /api/offres?q=java&ville=Casablanca&typeContrat=CDI (paramètres facultatifs). */
    @GetMapping
    public List<OffreResponse> lister(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) String ville,
                                      @RequestParam(required = false) TypeContrat typeContrat) {
        return offreService.rechercher(q, ville, typeContrat);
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

    /** AB#22 : réservé aux candidats – postuler à l'offre (le score de matching est calculé à ce moment). */
    @PostMapping("/{id}/candidatures")
    @ResponseStatus(HttpStatus.CREATED)
    public MaCandidatureResponse postuler(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                         @Valid @RequestBody(required = false) CandidatureRequest demande) {
        return candidatureService.postuler(JwtService.idUtilisateur(jwt), id,
                demande == null ? null : demande.lettreMotivation());
    }

    /** AB#17 : modification par le recruteur propriétaire de l'offre. */
    @PutMapping("/{id}")
    public OffreResponse modifier(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                  @Valid @RequestBody OffreRequest demande) {
        return offreService.modifier(id, demande, JwtService.idUtilisateur(jwt));
    }

    /** AB#17 : suppression par le recruteur propriétaire (refusée si l'offre a des candidatures). */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        offreService.supprimer(id, JwtService.idUtilisateur(jwt));
    }
}
