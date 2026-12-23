package com.codevision.smartrecruit.controller;

import com.codevision.smartrecruit.entity.CV;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** Réponse HTTP qui renvoie un CV PDF à afficher dans le navigateur. */
final class Fichiers {

    private Fichiers() {
    }

    static ResponseEntity<byte[]> pdf(CV cv) {
        String nom = cv.getNomFichier() == null ? "cv.pdf" : cv.getNomFichier();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(nom, StandardCharsets.UTF_8).build().toString())
                .body(cv.getContenu());
    }
}
