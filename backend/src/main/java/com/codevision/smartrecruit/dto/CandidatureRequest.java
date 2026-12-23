package com.codevision.smartrecruit.dto;

import jakarta.validation.constraints.Size;

/** Candidature à une offre (AB#22), avec une lettre de motivation facultative. */
public record CandidatureRequest(@Size(max = 5000) String lettreMotivation) {
}
