package tn.assurance.expertise.resource;

import java.net.URI;
import java.util.List;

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
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.commun.securite.Roles;
import tn.assurance.commun.securite.UtilisateurConnecte;
import tn.assurance.expertise.model.Mission;
import tn.assurance.expertise.service.MissionService;

@Path("/missions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MissionResource {

    @Inject
    MissionService missions;

    @Context
    SecurityContext securite;

    /** Appelé par sinistre-service, qui fait passer le sinistre à EN_EXPERTISE en même temps. */
    @POST
    @RolesAllowed(Roles.SYSTEME)
    public Response creer(@NotNull @Valid NouvelleMissionDto dto) {
        MissionDto cree = MissionDto.depuis(
                missions.creer(dto.sinistreId, dto.expertId, dto.typeSinistre, dto.description));
        return Response.created(URI.create("/missions/" + cree.id)).entity(cree).build();
    }

    /** Un expert ne voit que ses missions. */
    @GET
    @RolesAllowed({Roles.EXPERT, Roles.GESTIONNAIRE, Roles.SYSTEME})
    public List<MissionDto> lister(@QueryParam("sinistreId") String sinistreId) {
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        Long filtreExpert = u.est(Roles.EXPERT) ? u.id() : null;
        return missions.lister(lireNombre(sinistreId), filtreExpert).stream().map(MissionDto::depuis).toList();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({Roles.EXPERT, Roles.GESTIONNAIRE})
    public MissionDto lire(@PathParam("id") Long id) {
        Mission m = missions.trouver(id);
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        if (u.est(Roles.EXPERT) && !u.id().equals(m.getExpert().getUtilisateurId())) {
            throw ApiException.accesInterdit("Cette mission est confiée à un autre expert");
        }
        return MissionDto.depuis(m);
    }

    @PUT
    @Path("/{id}/rapport")
    @RolesAllowed(Roles.EXPERT)
    public MissionDto deposerRapport(@PathParam("id") Long id, @NotNull @Valid RapportDto dto) {
        return MissionDto.depuis(missions.deposerRapport(id, UtilisateurConnecte.de(securite).id(),
                dto.montantEstime, dto.rapport));
    }

    /** Annule la mission ; le gestionnaire peut ensuite désigner un autre expert. */
    @DELETE
    @Path("/{id}")
    @RolesAllowed(Roles.GESTIONNAIRE)
    public MissionDto annuler(@PathParam("id") Long id) {
        return MissionDto.depuis(missions.annuler(id));
    }

    private static Long lireNombre(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(valeur);
        } catch (NumberFormatException e) {
            throw ApiException.requeteInvalide("PARAMETRE_INVALIDE", "sinistreId doit être un nombre");
        }
    }
}
