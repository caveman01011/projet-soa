package tn.assurance.client.service;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import tn.assurance.client.model.Role;

/**
 * Crée les comptes de démonstration au premier démarrage. L'ordre compte :
 * l'expert reçoit l'id 2, utilisé par expertise-service, et l'assuré l'id 3, utilisé par contrat-service.
 */
@Singleton
@Startup
public class ComptesDemo {

    @Inject
    UtilisateurService utilisateurs;

    @PostConstruct
    void creer() {
        if (utilisateurs.estVide()) {
            utilisateurs.creer("Gestionnaire Démo", "gestionnaire@assurance.tn", "Gestion123!", Role.GESTIONNAIRE);
            utilisateurs.creer("Expert Démo", "expert@assurance.tn", "Expert123!", Role.EXPERT);
            utilisateurs.creer("Assuré Démo", "assure@assurance.tn", "Assure123!", Role.ASSURE);
        }
    }
}
