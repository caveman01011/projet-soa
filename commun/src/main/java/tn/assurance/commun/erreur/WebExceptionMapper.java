package tn.assurance.commun.erreur;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class WebExceptionMapper implements ExceptionMapper<WebApplicationException> {

    /** Erreurs levées par JAX-RS lui-même : URL inconnue (404), méthode non permise (405)... */
    @Override
    public Response toResponse(WebApplicationException e) {
        int status = e.getResponse().getStatus();
        String code = switch (status) {
            case 400 -> "REQUETE_INVALIDE";
            case 404 -> "RESSOURCE_INTROUVABLE";
            case 405 -> "METHODE_NON_PERMISE";
            case 415 -> "FORMAT_NON_SUPPORTE";
            default -> "ERREUR_HTTP";
        };
        String message = e.getResponse().getStatusInfo().getReasonPhrase();
        return Response.status(status)
                .entity(new ErreurDto(code, message, status))
                .type(MediaType.APPLICATION_JSON).build();
    }
}
