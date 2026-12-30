package tn.assurance.contrat.resource;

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
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.commun.securite.Roles;
import tn.assurance.commun.securite.UtilisateurConnecte;
import tn.assurance.contrat.model.Contrat;
import tn.assurance.contrat.model.StatutContrat;
import tn.assurance.contrat.service.ContratService;

@Path("/contrats")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ContratResource {

    @Inject
    ContratService contrats;

    @Context
    SecurityContext securite;

    /** Un assuré ne voit que ses contrats, quel que soit le filtre demandé. */
    @GET
    @RolesAllowed({Roles.ASSURE, Roles.GESTIONNAIRE})
    public List<ContratDto> lister(@QueryParam("clientId") String clientId) {
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        Long filtre = u.est(Roles.ASSURE) ? u.id() : lireNombre(clientId);
        return contrats.lister(filtre).stream().map(ContratDto::depuis).toList();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({Roles.ASSURE, Roles.GESTIONNAIRE, Roles.SYSTEME})
    public ContratDto lire(@PathParam("id") Long id) {
        Contrat c = contrats.trouver(id);
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        if (u.est(Roles.ASSURE) && !u.id().equals(c.getClientId())) {
            throw ApiException.accesInterdit("Ce contrat ne vous appartient pas");
        }
        return ContratDto.depuis(c);
    }

    @POST
    @RolesAllowed(Roles.GESTIONNAIRE)
    public Response creer(@NotNull @Valid ContratDto dto) {
        Contrat contrat = new Contrat(dto.clientId, dto.dateDebut, dto.dateFin);
        contrat.setStatut(statutOuActif(dto));
        dto.garanties.forEach(g -> contrat.ajouterGarantie(g.versEntite()));
        ContratDto cree = ContratDto.depuis(contrats.creer(contrat));
        return Response.created(URI.create("/contrats/" + cree.id)).entity(cree).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed(Roles.GESTIONNAIRE)
    public ContratDto modifier(@PathParam("id") Long id, @NotNull @Valid ContratDto dto) {
        return ContratDto.depuis(contrats.modifier(id, dto.dateDebut, dto.dateFin, statutOuActif(dto),
                dto.garanties.stream().map(GarantieDto::versEntite).toList()));
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed(Roles.GESTIONNAIRE)
    public Map<String, String> supprimer(@PathParam("id") Long id) {
        contrats.supprimer(id);
        return Map.of("message", "Contrat " + id + " supprimé");
    }

    private static StatutContrat statutOuActif(ContratDto dto) {
        return dto.statut == null ? StatutContrat.ACTIF : dto.statut;
    }

    private static Long lireNombre(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(valeur);
        } catch (NumberFormatException e) {
            throw ApiException.requeteInvalide("PARAMETRE_INVALIDE", "clientId doit être un nombre");
        }
    }
}
