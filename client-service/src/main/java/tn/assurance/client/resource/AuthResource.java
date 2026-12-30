package tn.assurance.client.resource;

import java.net.URI;

import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import tn.assurance.client.model.Role;
import tn.assurance.client.service.UtilisateurService;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    UtilisateurService utilisateurs;

    /** Inscription publique : le rôle est toujours ASSURE. */
    @POST
    @Path("/register")
    @PermitAll
    public Response inscrire(@NotNull @Valid InscriptionDto dto) {
        ClientDto cree = ClientDto.depuis(utilisateurs.creer(dto.nom, dto.email, dto.motDePasse, Role.ASSURE));
        return Response.created(URI.create("/clients/" + cree.id)).entity(cree).build();
    }

    @POST
    @Path("/login")
    @PermitAll
    public JetonDto connecter(@NotNull @Valid ConnexionDto dto) {
        return new JetonDto(utilisateurs.connecter(dto.email, dto.motDePasse),
                UtilisateurService.DUREE_JETON.toSeconds());
    }
}
