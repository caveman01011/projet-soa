package tn.assurance.expertise.service;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;

/** Enregistre l'expert de démonstration (compte 2 de client-service) au premier démarrage. */
@Singleton
@Startup
public class ExpertDemo {

    @Inject
    ExpertService experts;

    @PostConstruct
    void creer() {
        if (experts.lister().isEmpty()) {
            experts.creer(2L, "Expert Démo", "Automobile");
        }
    }
}
