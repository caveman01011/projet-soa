package tn.assurance.notification.resource;

import java.util.List;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import tn.assurance.commun.securite.Roles;
import tn.assurance.commun.securite.UtilisateurConnecte;
import tn.assurance.notification.service.NotificationService;

/** Lecture seule : les notifications sont créées par les événements, jamais par l'API. */
@Path("/notifications")
@Produces(MediaType.APPLICATION_JSON)
public class NotificationResource {

    @Inject
    NotificationService notifications;

    @Context
    SecurityContext securite;

    @GET
    @RolesAllowed({Roles.ASSURE, Roles.GESTIONNAIRE})
    public List<NotificationDto> lister() {
        UtilisateurConnecte u = UtilisateurConnecte.de(securite);
        return notifications.lister(u.est(Roles.ASSURE) ? u.email() : null).stream()
                .map(NotificationDto::depuis).toList();
    }
}
