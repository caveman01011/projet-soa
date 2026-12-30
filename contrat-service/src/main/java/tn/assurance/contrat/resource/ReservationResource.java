package tn.assurance.contrat.resource;

import java.net.URI;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import tn.assurance.commun.securite.Roles;
import tn.assurance.contrat.service.ReservationService;

/** Réservé à la saga de sinistre-service : un utilisateur ne peut pas toucher au plafond directement. */
@Path("/contrats/{id}/reservations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ReservationResource {

    @Inject
    ReservationService reservations;

    @POST
    @RolesAllowed(Roles.SYSTEME)
    public Response reserver(@PathParam("id") Long contratId, @NotNull @Valid ReservationDto dto) {
        ReservationDto r = ReservationDto.depuis(
                reservations.reserver(contratId, dto.reference, dto.type, dto.montant));
        return Response.created(URI.create("/contrats/" + contratId + "/reservations/" + r.reference))
                .entity(r).build();
    }

    @PUT
    @Path("/{ref}")
    @RolesAllowed(Roles.SYSTEME)
    public ReservationDto confirmer(@PathParam("id") Long contratId, @PathParam("ref") String reference) {
        return ReservationDto.depuis(reservations.confirmer(contratId, reference));
    }

    @DELETE
    @Path("/{ref}")
    @RolesAllowed(Roles.SYSTEME)
    public ReservationDto liberer(@PathParam("id") Long contratId, @PathParam("ref") String reference) {
        return ReservationDto.depuis(reservations.liberer(contratId, reference));
    }
}
