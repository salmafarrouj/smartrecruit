package com.codevision.smartrecruit.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Contrôles de l'import du CV (AB#21) : PDF uniquement, 5 Mo maximum. */
class CvServiceTest {

    private static final byte[] PDF = "%PDF-1.4 ...".getBytes(StandardCharsets.US_ASCII);

    @Test
    void unPdfEstAccepte() {
        assertDoesNotThrow(() -> CvService.verifierPdf("mon_cv.PDF", PDF));
    }

    @Test
    void unFichierQuiNEstPasUnPdfEstRefuse() {
        byte[] word = "PK..docx".getBytes(StandardCharsets.US_ASCII);
        assertThrows(ResponseStatusException.class, () -> CvService.verifierPdf("cv.docx", word));
        // extension .pdf mais contenu qui n'est pas un PDF
        assertThrows(ResponseStatusException.class, () -> CvService.verifierPdf("cv.pdf", word));
    }

    @Test
    void unFichierDePlusDe5MoEstRefuse() {
        byte[] gros = new byte[(int) CvService.TAILLE_MAX + 1];
        System.arraycopy(PDF, 0, gros, 0, PDF.length);
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> CvService.verifierPdf("cv.pdf", gros));
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, e.getStatusCode());
    }

    @Test
    void unFichierVideEstRefuse() {
        assertThrows(ResponseStatusException.class, () -> CvService.verifierPdf("cv.pdf", new byte[0]));
    }
}
