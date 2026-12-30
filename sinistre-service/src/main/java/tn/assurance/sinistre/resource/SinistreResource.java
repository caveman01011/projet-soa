package tn.assurance.sinistre.resource;

import java.net.URI;
import java.util.List;
import java.util.Map;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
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
import tn.assurance.sinistre.model.Sinistre;
import tn.assurance.sinistre.model.StatutSinistre;
import tn.assurance.sinistre.service.GestionSinistre;
import tn.assurance.sinistre.service.SagaJournal;
import tn.assurance.sinistre.service.SinistreService;

@Path("/sinistres")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SinistreResource {

    @Inject
    SinistreService sinistres;

    @Inject
    GestionSinistre gestion;

    @Inject
    SagaJournal journal;

    @Context
    SecurityContext securite;

    @POST
    @RolesAllowed(Roles.ASSURE)
    public Response declarer(@NotNull @Valid DeclarationDto dto) {
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        SinistreDto cree = vue(gestion.declarer(new Sinistre(dto.contratId, u.id(), u.email(), dto.type,
                dto.dateSurvenance, dto.description, dto.ribBeneficiaire)));
        return Response.created(URI.create("/sinistres/" + cree.id)).entity(cree).build();
    }

    /** Un assuré ne voit que ses sinistres. */
    @GET
    @RolesAllowed({Roles.ASSURE, Roles.GESTIONNAIRE})
    public PageDto lister(@QueryParam("statut") String statut,
            @QueryParam("page") @DefaultValue("0") String page,
            @QueryParam("taille") @DefaultValue("20") String taille) {
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        Long client = u.est(Roles.ASSURE) ? u.id() : null;
        StatutSinistre filtre = lireStatut(statut);
        PageDto resultat = new PageDto();
        resultat.page = lireEntier("page", page, 0, 1_000_000);
        resultat.taille = lireEntier("taille", taille, 1, 100);
        resultat.total = sinistres.compter(client, filtre);
        resultat.contenu = sinistres.lister(client, filtre, resultat.page, resultat.taille).stream()
                .map(this::vue).toList();
        return resultat;
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({Roles.ASSURE, Roles.GESTIONNAIRE})
    public SinistreDto lire(@PathParam("id") Long id) {
        return vue(trouverAutorise(id));
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed({Roles.ASSURE, Roles.GESTIONNAIRE})
    public SinistreDto modifier(@PathParam("id") Long id, @NotNull @Valid ModificationDto dto) {
        trouverAutorise(id);
        return vue(sinistres.modifier(id, dto.description, dto.ribBeneficiaire));
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed({Roles.ASSURE, Roles.GESTIONNAIRE})
    public Map<String, String> supprimer(@PathParam("id") Long id) {
        trouverAutorise(id);
        sinistres.supprimer(id);
        return Map.of("message", "Sinistre " + id + " supprimé");
    }

    @POST
    @Path("/{id}/expertise")
    @RolesAllowed(Roles.GESTIONNAIRE)
    public Response assignerExpert(@PathParam("id") Long id, @NotNull @Valid ExpertiseDto dto) {
        return Response.status(201).entity(vue(gestion.assignerExpert(id, dto.expertId))).build();
    }

    /** 200 signifie que la saga s'est terminée proprement ; le champ statut dit si l'assuré est payé. */
    @POST
    @Path("/{id}/indemnisation")
    @RolesAllowed(Roles.GESTIONNAIRE)
    public SinistreDto indemniser(@PathParam("id") Long id) {
        return vue(gestion.indemniser(id));
    }

    /** Journal de la saga, pour montrer ce qui a été fait et défait. */
    @GET
    @Path("/{id}/indemnisation")
    @RolesAllowed(Roles.GESTIONNAIRE)
    public List<EtapeDto> etapes(@PathParam("id") Long id) {
        sinistres.trouver(id);
        return journal.etapes(id).stream().map(EtapeDto::depuis).toList();
    }

    @POST
    @Path("/{id}/rejet")
    @RolesAllowed(Roles.GESTIONNAIRE)
    public SinistreDto rejeter(@PathParam("id") Long id, @NotNull @Valid RejetDto dto) {
        return vue(sinistres.rejeter(id, dto.motif));
    }

    private Sinistre trouverAutorise(Long id) {
        Sinistre s = sinistres.trouver(id);
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        if (u.est(Roles.ASSURE) && !u.id().equals(s.getClientId())) {
            throw ApiException.accesInterdit("Ce sinistre ne vous appartient pas");
        }
        return s;
    }

    private SinistreDto vue(Sinistre s) {
        return SinistreDto.depuis(s, UtilisateurConnecte.de(securite).est(Roles.GESTIONNAIRE));
    }

    private static StatutSinistre lireStatut(String statut) {
        if (statut == null || statut.isBlank()) {
            return null;
        }
        try {
            return StatutSinistre.valueOf(statut);
        } catch (IllegalArgumentException e) {
            throw ApiException.requeteInvalide("PARAMETRE_INVALIDE", "Statut inconnu : " + statut);
        }
    }

    private static int lireEntier(String nom, String valeur, int min, int max) {
        try {
            int n = Integer.parseInt(valeur);
            if (n >= min && n <= max) {
                return n;
            }
        } catch (NumberFormatException e) {
            // Même erreur que pour une valeur hors limites.
        }
        throw ApiException.requeteInvalide("PARAMETRE_INVALIDE", nom + " doit être un entier entre " + min + " et " + max);
    }
}
