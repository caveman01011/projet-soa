package tn.assurance.commun.erreur;

import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ValidationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    /** Une contrainte Bean Validation (@NotNull, @Positive...) n'est pas respectée : 400. */
    @Override
    public Response toResponse(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .map(v -> champ(v.getPropertyPath().toString()) + " " + v.getMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return Response.status(400)
                .entity(new ErreurDto("DONNEES_INVALIDES", message, 400))
                .type(MediaType.APPLICATION_JSON).build();
    }

    /** "creer.arg0.garanties[0].plafond" devient "garanties[0].plafond". */
    private static String champ(String chemin) {
        String[] morceaux = chemin.split("\\.", 3);
        return morceaux[morceaux.length - 1];
    }
}
