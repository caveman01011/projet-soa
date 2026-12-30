package tn.assurance.expertise.resource;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/** Active JAX-RS : toutes les ressources du service sont publiées sous /api. */
@ApplicationPath("/api")
public class RestRouter extends Application {
}
