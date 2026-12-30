package tn.assurance.commun.erreur;

import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class JsonInvalideMapper implements ExceptionMapper<ProcessingException> {

    /** Le corps de la requête n'est pas un JSON lisible, ou une valeur a un mauvais type : 400. */
    @Override
    public Response toResponse(ProcessingException e) {
        return Response.status(400)
                .entity(new ErreurDto("JSON_INVALIDE", "Le corps de la requête n'est pas un JSON valide pour cette opération", 400))
                .type(MediaType.APPLICATION_JSON).build();
    }
}
