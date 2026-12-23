package com.codevision.smartrecruit.security;

import com.codevision.smartrecruit.entity.Utilisateur;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Génère le jeton JWT remis à l'utilisateur après connexion ou inscription. */
@Service
public class JwtService {

    private final JwtEncoder encodeur;
    private final long expirationMinutes;

    public JwtService(JwtEncoder encodeur, @Value("${app.jwt.expiration-minutes:480}") long expirationMinutes) {
        this.encodeur = encodeur;
        this.expirationMinutes = expirationMinutes;
    }

    public String generer(Utilisateur utilisateur) {
        Instant maintenant = Instant.now();
        JwtClaimsSet revendications = JwtClaimsSet.builder()
                .issuer("smartrecruit")
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(expirationMinutes, ChronoUnit.MINUTES))
                .subject(utilisateur.getEmail())
                .claim("uid", utilisateur.getId())
                .claim("role", utilisateur.getRole().name())
                .build();
        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        return encodeur.encode(JwtEncoderParameters.from(entete, revendications)).getTokenValue();
    }

    /** Identifiant de l'utilisateur connecté, lu dans son jeton. */
    public static Long idUtilisateur(Jwt jwt) {
        Object uid = jwt.getClaim("uid");
        return uid instanceof Number n ? n.longValue() : Long.valueOf(String.valueOf(uid));
    }
}
