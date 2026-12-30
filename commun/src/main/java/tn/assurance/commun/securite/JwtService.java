package tn.assurance.commun.securite;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import jakarta.enterprise.context.ApplicationScoped;
import tn.assurance.commun.Config;

/** Signe et vérifie les JWT (HMAC-SHA256). Tous les services partagent le secret JWT_SECRET. */
@ApplicationScoped
public class JwtService {

    private static final String EMETTEUR = "client-service";

    private final byte[] secret;

    public JwtService() {
        this(Config.lire("JWT_SECRET", ""));
    }

    public JwtService(String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (this.secret.length < 32) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins 32 octets");
        }
    }

    public String creer(UtilisateurConnecte u, Duration duree) {
        JWTClaimsSet contenu = new JWTClaimsSet.Builder()
                .issuer(EMETTEUR)
                .subject(String.valueOf(u.id()))
                .claim("nom", u.nom())
                .claim("email", u.email())
                .claim("role", u.role())
                .expirationTime(Date.from(Instant.now().plus(duree)))
                .build();
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), contenu);
            jwt.sign(new MACSigner(secret));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Signature du JWT impossible", e);
        }
    }

    /** Jeton très court utilisé quand un service en appelle un autre. */
    public String jetonSysteme() {
        return creer(new UtilisateurConnecte(0L, "systeme", "systeme@interne", Roles.SYSTEME), Duration.ofMinutes(1));
    }

    /** Retourne l'utilisateur, ou null si le jeton est illisible, falsifié ou expiré. */
    public UtilisateurConnecte verifier(String jeton) {
        try {
            SignedJWT jwt = SignedJWT.parse(jeton);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(new MACVerifier(secret))) {
                return null;
            }
            JWTClaimsSet c = jwt.getJWTClaimsSet();
            if (!EMETTEUR.equals(c.getIssuer()) || c.getExpirationTime() == null
                    || c.getExpirationTime().before(new Date())) {
                return null;
            }
            return new UtilisateurConnecte(Long.valueOf(c.getSubject()), c.getStringClaim("nom"),
                    c.getStringClaim("email"), c.getStringClaim("role"));
        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            return null;
        }
    }
}
