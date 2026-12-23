package com.codevision.smartrecruit.ia;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

/** Extraction du texte d'un PDF avec Apache PDFBox (analyse intégrée au back-end). */
public final class AnalyseurPdf {

    private AnalyseurPdf() {
    }

    public static String extraireTexte(byte[] pdf) {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le PDF est illisible ou protégé");
        }
    }
}
