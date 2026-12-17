package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.dto.OffreRequest;
import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.service.OffreService;
import jakarta.validation.Valid;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OffreResponse publier(@Valid @RequestBody OffreRequest demande) {
        return offreService.publier(demande);
    }
}
