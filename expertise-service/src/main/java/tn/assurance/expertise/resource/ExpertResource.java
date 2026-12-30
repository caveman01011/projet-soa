package tn.assurance.expertise.resource;

import java.net.URI;
import java.util.List;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import tn.assurance.commun.securite.Roles;
import tn.assurance.expertise.service.ExpertService;

@Path("/experts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ExpertResource {

    @Inject
    ExpertService experts;

    @GET
    @RolesAllowed(Roles.GESTIONNAIRE)
    public List<ExpertDto> lister() {
        return experts.lister().stream().map(ExpertDto::depuis).toList();
    }

    @POST
    @RolesAllowed(Roles.GESTIONNAIRE)
    public Response creer(@NotNull @Valid ExpertDto dto) {
        ExpertDto cree = ExpertDto.depuis(experts.creer(dto.utilisateurId, dto.nom, dto.specialite));
        return Response.created(URI.create("/experts/" + cree.id)).entity(cree).build();
    }
}
