package tn.assurance.client.resource;

import java.net.URI;
import java.util.List;
import java.util.Map;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import tn.assurance.client.model.Role;
import tn.assurance.client.service.UtilisateurService;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.commun.securite.Roles;
import tn.assurance.commun.securite.UtilisateurConnecte;

@Path("/clients")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ClientResource {

    @Inject
    UtilisateurService utilisateurs;

    @Context
    SecurityContext securite;

    @GET
    @RolesAllowed(Roles.GESTIONNAIRE)
    public List<ClientDto> lister(@QueryParam("role") String role) {
        return utilisateurs.lister(lireRole(role)).stream().map(ClientDto::depuis).toList();
    }

    @POST
    @RolesAllowed(Roles.GESTIONNAIRE)
    public Response creer(@NotNull @Valid NouveauCompteDto dto) {
        ClientDto cree = ClientDto.depuis(utilisateurs.creer(dto.nom, dto.email, dto.motDePasse, dto.role));
        return Response.created(URI.create("/clients/" + cree.id)).entity(cree).build();
    }

    @GET
    @Path("/{id}")
    public ClientDto lire(@PathParam("id") Long id) {
        verifierAcces(id);
        return ClientDto.depuis(utilisateurs.trouver(id));
    }

    @PUT
    @Path("/{id}")
    public ClientDto modifier(@PathParam("id") Long id, @NotNull @Valid ModificationDto dto) {
        verifierAcces(id);
        return ClientDto.depuis(utilisateurs.modifier(id, dto.nom, dto.email, dto.motDePasse));
    }

    @DELETE
    @Path("/{id}")
    public Map<String, String> supprimer(@PathParam("id") Long id) {
        verifierAcces(id);
        utilisateurs.supprimer(id);
        return Map.of("message", "Client " + id + " supprimé");
    }

    /** Chacun accède à son propre compte ; le gestionnaire accède à tous. */
    private void verifierAcces(Long id) {
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        if (!u.est(Roles.GESTIONNAIRE) && !u.id().equals(id)) {
            throw ApiException.accesInterdit("Ce compte ne vous appartient pas");
        }
    }

    private static Role lireRole(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        try {
            return Role.valueOf(role);
        } catch (IllegalArgumentException e) {
            throw ApiException.requeteInvalide("ROLE_INVALIDE", "Rôle inconnu : " + role);
        }
    }
}
