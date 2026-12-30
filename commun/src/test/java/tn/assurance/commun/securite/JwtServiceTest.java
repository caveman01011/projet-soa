package tn.assurance.commun.securite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final UtilisateurConnecte SAMI = new UtilisateurConnecte(3L, "Sami", "sami@mail.tn", Roles.ASSURE);

    private final JwtService jwt = new JwtService("un-secret-de-test-de-plus-de-32-octets");

    @Test
    void unJetonSigneRedonneLUtilisateur() {
        assertEquals(SAMI, jwt.verifier(jwt.creer(SAMI, Duration.ofMinutes(5))));
    }

    @Test
    void unJetonExpireEstRefuse() {
        assertNull(jwt.verifier(jwt.creer(SAMI, Duration.ofMinutes(-1))));
    }

    @Test
    void unJetonSigneAvecUnAutreSecretEstRefuse() {
        JwtService autre = new JwtService("un-autre-secret-de-plus-de-32-octets!!");
        assertNull(jwt.verifier(autre.creer(SAMI, Duration.ofMinutes(5))));
    }

    @Test
    void unTexteQuelconqueEstRefuse() {
        assertNull(jwt.verifier("pas.un.jeton"));
    }

    @Test
    void unSecretTropCourtEstRefuse() {
        assertThrows(IllegalStateException.class, () -> new JwtService("court"));
    }
}
