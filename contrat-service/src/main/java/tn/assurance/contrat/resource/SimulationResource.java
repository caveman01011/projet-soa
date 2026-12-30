package tn.assurance.contrat.resource;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import tn.assurance.commun.securite.Roles;
import tn.assurance.contrat.service.SimulateurPannes;

/** Démonstration seulement : active ou coupe les pannes volontaires. */
@Path("/simulation")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SimulationResource {

    @Inject
    SimulateurPannes pannes;

    @GET
    @RolesAllowed(Roles.GESTIONNAIRE)
    public SimulationDto lire() {
        SimulationDto dto = new SimulationDto();
        dto.echecReserver = pannes.isEchecReserver();
        dto.echecConfirmer = pannes.isEchecConfirmer();
        return dto;
    }

    @PUT
    @RolesAllowed(Roles.GESTIONNAIRE)
    public SimulationDto regler(@NotNull SimulationDto dto) {
        pannes.regler(dto.echecReserver, dto.echecConfirmer);
        return lire();
    }
}
