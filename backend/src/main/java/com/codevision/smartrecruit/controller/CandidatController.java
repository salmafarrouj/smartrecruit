package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.CvResponse;
import com.codevision.smartrecruit.dto.MaCandidatureResponse;
import com.codevision.smartrecruit.security.JwtService;
import com.codevision.smartrecruit.service.CandidatureService;
import com.codevision.smartrecruit.service.CvService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/** Espace candidat (réservé au rôle CANDIDAT) : CV (AB#21, AB#31) et suivi des candidatures (AB#26). */
@RestController
@RequestMapping("/api/candidat")
public class CandidatController {

    private final CvService cvService;
    private final CandidatureService candidatureService;

    public CandidatController(CvService cvService, CandidatureService candidatureService) {
        this.cvService = cvService;
        this.candidatureService = candidatureService;
    }

    /** Import du CV PDF (champ « fichier » d'un formulaire multipart). */
    @PostMapping(value = "/cv", consumes = "multipart/form-data")
    public CvResponse importerCv(@AuthenticationPrincipal Jwt jwt, @RequestParam("fichier") MultipartFile fichier) throws IOException {
        return cvService.importer(JwtService.idUtilisateur(jwt), fichier.getOriginalFilename(), fichier.getBytes());
    }

    @GetMapping("/cv")
    public CvResponse monCv(@AuthenticationPrincipal Jwt jwt) {
        return cvService.lire(JwtService.idUtilisateur(jwt));
    }

    @GetMapping("/cv/fichier")
    public ResponseEntity<byte[]> monCvFichier(@AuthenticationPrincipal Jwt jwt) {
        return Fichiers.pdf(cvService.fichier(JwtService.idUtilisateur(jwt)));
    }

    @GetMapping("/candidatures")
    public List<MaCandidatureResponse> mesCandidatures(@AuthenticationPrincipal Jwt jwt) {
        return candidatureService.mesCandidatures(JwtService.idUtilisateur(jwt));
    }
}
