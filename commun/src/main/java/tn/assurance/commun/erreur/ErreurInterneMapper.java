package tn.assurance.commun.erreur;

import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ErreurInterneMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(ErreurInterneMapper.class.getName());

    /** Tout le reste est une panne : 500, avec le détail dans les journaux et pas dans la réponse. */
    @Override
    public Response toResponse(Throwable e) {
        LOG.log(Level.SEVERE, "Erreur non prévue", e);
        return Response.status(500)
                .entity(new ErreurDto("ERREUR_INTERNE", "Une erreur interne est survenue", 500))
                .type(MediaType.APPLICATION_JSON).build();
    }
}
