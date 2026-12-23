package com.codevision.smartrecruit.ia;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** Appels HTTP vers le module IA Python (FastAPI) : POST /analyse et POST /matching. */
@Component
public class IaClient {

    private final RestClient client;

    public IaClient(@Value("${app.ia.url:}") String url) {
        if (url == null || url.isBlank()) {
            this.client = null;
        } else {
            SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
            fabrique.setConnectTimeout(5_000);
            fabrique.setReadTimeout(60_000); // l'offre gratuite peut mettre du temps à se réveiller
            this.client = RestClient.builder().baseUrl(url).requestFactory(fabrique).build();
        }
    }

    /** Vrai si l'adresse du module IA est configurée (variable IA_URL). */
    public boolean actif() {
        return client != null;
    }

    public AnalyseIa analyser(byte[] pdf, String nomFichier) {
        MultiValueMap<String, Object> parties = new LinkedMultiValueMap<>();
        parties.add("fichier", new ByteArrayResource(pdf) {
            @Override
            public String getFilename() {
                return nomFichier;
            }
        });
        return client.post().uri("/analyse")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parties)
                .retrieve()
                .body(AnalyseIa.class);
    }

    public MatchingIa matching(List<String> competencesCandidat, List<String> competencesOffre) {
        return client.post().uri("/matching")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("competences_cv", competencesCandidat, "competences_offre", competencesOffre))
                .retrieve()
                .body(MatchingIa.class);
    }

    public record AnalyseIa(String texte, List<String> competences) {
    }

    public record MatchingIa(double score, List<String> correspondantes, List<String> manquantes) {
    }
}
