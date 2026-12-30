package tn.assurance.sinistre.appel;

import java.util.concurrent.TimeUnit;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import tn.assurance.commun.erreur.ErreurDto;
import tn.assurance.commun.securite.JwtService;

/** Appel HTTP vers un autre service, avec le jeton SYSTEME et un délai maximal. */
@ApplicationScoped
public class AppelRest {

    @Inject
    JwtService jwt;

    private final Client client = ClientBuilder.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build();

    public <T> T appeler(String service, String methode, String url, Object corps, GenericType<T> typeReponse) {
        Entity<?> entite = corps == null ? null : Entity.json(corps);
        try (Response reponse = client.target(url)
                .request(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.jetonSysteme())
                .method(methode, entite)) {
            int status = reponse.getStatus();
            if (status >= 200 && status < 300) {
                return reponse.readEntity(typeReponse);
            }
            if (status >= 400 && status < 500) {
                ErreurDto erreur = reponse.readEntity(ErreurDto.class);
                throw new AppelRefuseException(status, erreur.code, erreur.message);
            }
            throw new ServiceIndisponibleException(service, null);
        } catch (ProcessingException e) {
            throw new ServiceIndisponibleException(service, e);
        }
    }

    @PreDestroy
    void fermer() {
        client.close();
    }
}
