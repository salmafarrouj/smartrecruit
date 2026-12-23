package com.codevision.smartrecruit.ia;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Lecture d'un vrai PDF (AB#31). */
class AnalyseurPdfTest {

    private static byte[] cv(String ligne) throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream contenu = new PDPageContentStream(document, page)) {
                contenu.beginText();
                contenu.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                contenu.newLineAtOffset(72, 700);
                contenu.showText(ligne);
                contenu.endText();
            }
            document.save(sortie);
            return sortie.toByteArray();
        }
    }

    @Test
    void lesCompetencesSontTrouveesDansUnVraiPdf() throws IOException {
        IaService ia = new IaService(new IaClient(""));
        AnalyseCv analyse = ia.analyserCv(cv("Developpeuse React, Docker et PostgreSQL"), "cv.pdf");

        assertTrue(analyse.texte().contains("React"));
        assertEquals(java.util.List.of("Docker", "PostgreSQL", "React"), analyse.competences());
        assertEquals(IaService.SOURCE_INTEGREE, analyse.source());
    }

    @Test
    void unPdfIllisibleEstRefuse() {
        byte[] fauxPdf = "%PDF-1.4 contenu abime".getBytes(StandardCharsets.US_ASCII);
        assertThrows(ResponseStatusException.class, () -> AnalyseurPdf.extraireTexte(fauxPdf));
    }
}
