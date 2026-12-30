package tn.assurance.commun.securite;

import java.security.Principal;

import jakarta.ws.rs.core.SecurityContext;

/** Identité lue dans le JWT. */
public record UtilisateurConnecte(Long id, String nom, String email, String role) implements Principal {

    public static UtilisateurConnecte de(SecurityContext contexte) {
        return (UtilisateurConnecte) contexte.getUserPrincipal();
    }

    @Override
    public String getName() {
        return email;
    }

    public boolean est(String unRole) {
        return unRole.equals(role);
    }
}
