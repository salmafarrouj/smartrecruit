package com.codevision.smartrecruit.security;

import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;

import static org.junit.jupiter.api.Assertions.*;

/** Tests du jeton JWT (sprint 3 : AB#12, AB#13). */
class JwtServiceTest {

    private final JwtConfig config = new JwtConfig();
    private final SecretKey cle = config.jwtSecretKey("cle-de-test-smartrecruit-0123456789-abcdefghij");
    private final JwtService service = new JwtService(config.jwtEncoder(cle), 60);
    private final JwtDecoder decodeur = config.jwtDecoder(cle);

    private Candidat candidat() {
        Candidat c = new Candidat();
        c.setId(7L);
        c.setEmail("candidat@demo.ma");
        c.setRole(Role.CANDIDAT);
        return c;
    }

    @Test
    void leJetonContientLEmailLeRoleEtLIdentifiant() {
        Jwt jwt = decodeur.decode(service.generer(candidat()));

        assertEquals("candidat@demo.ma", jwt.getSubject());
        assertEquals("CANDIDAT", jwt.getClaimAsString("role"));
        assertEquals(7L, JwtService.idUtilisateur(jwt));
        assertNotNull(jwt.getExpiresAt());
    }

    @Test
    void unJetonSigneAvecUneAutreCleEstRefuse() {
        JwtConfig autre = new JwtConfig();
        SecretKey autreCle = autre.jwtSecretKey("une-autre-cle-secrete-tout-a-fait-differente-987654");
        String jeton = new JwtService(autre.jwtEncoder(autreCle), 60).generer(candidat());

        assertThrows(JwtException.class, () -> decodeur.decode(jeton));
    }

    @Test
    void uneCleTropCourteEstRefusee() {
        assertThrows(IllegalStateException.class, () -> config.jwtSecretKey("trop-courte"));
    }
}
