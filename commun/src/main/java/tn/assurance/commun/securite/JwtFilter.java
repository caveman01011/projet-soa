package tn.assurance.commun.securite;

import java.security.Principal;
import java.util.Arrays;

import jakarta.annotation.Priority;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;
import tn.assurance.commun.erreur.ErreurDto;

/**
 * Contrôle le JWT avant chaque méthode REST.
 * &#64;PermitAll : public. &#64;RolesAllowed : réservé à ces rôles. Sans annotation : tout utilisateur connecté.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtFilter implements ContainerRequestFilter {

    @Inject
    JwtService jwt;

    @Context
    ResourceInfo ressource;

    @Override
    public void filter(ContainerRequestContext requete) {
        if (ressource.getResourceMethod().isAnnotationPresent(PermitAll.class)) {
            return;
        }
        String entete = requete.getHeaderString(HttpHeaders.AUTHORIZATION);
        UtilisateurConnecte utilisateur = entete != null && entete.startsWith("Bearer ")
                ? jwt.verifier(entete.substring(7).trim())
                : null;
        if (utilisateur == null) {
            refuser(requete, 401, "NON_AUTHENTIFIE", "Jeton JWT absent, invalide ou expiré");
            return;
        }
        RolesAllowed roles = ressource.getResourceMethod().getAnnotation(RolesAllowed.class);
        if (roles != null && !Arrays.asList(roles.value()).contains(utilisateur.role())) {
            refuser(requete, 403, "ACCES_INTERDIT", "Le rôle " + utilisateur.role() + " ne permet pas cette opération");
            return;
        }
        requete.setSecurityContext(new ContexteJwt(utilisateur, requete.getSecurityContext().isSecure()));
    }

    private static void refuser(ContainerRequestContext requete, int status, String code, String message) {
        Response.ResponseBuilder reponse = Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErreurDto(code, message, status));
        if (status == 401) {
            reponse.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        requete.abortWith(reponse.build());
    }

    private record ContexteJwt(UtilisateurConnecte utilisateur, boolean isSecure) implements SecurityContext {

        @Override
        public Principal getUserPrincipal() {
            return utilisateur;
        }

        @Override
        public boolean isUserInRole(String role) {
            return utilisateur.est(role);
        }

        @Override
        public String getAuthenticationScheme() {
            return "Bearer";
        }
    }
}
