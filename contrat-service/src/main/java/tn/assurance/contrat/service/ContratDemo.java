package tn.assurance.contrat.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import tn.assurance.contrat.model.Contrat;
import tn.assurance.contrat.model.Garantie;
import tn.assurance.contrat.model.TypeGarantie;

/** Crée un contrat pour l'assuré de démonstration (client 3) au premier démarrage. */
@Singleton
@Startup
public class ContratDemo {

    @Inject
    ContratService contrats;

    @PostConstruct
    void creer() {
        if (contrats.lister(null).isEmpty()) {
            LocalDate debut = LocalDate.now().minusMonths(6);
            Contrat c = new Contrat(3L, debut, debut.plusYears(2));
            c.ajouterGarantie(new Garantie(TypeGarantie.ACCIDENT, new BigDecimal("10000"), new BigDecimal("300")));
            c.ajouterGarantie(new Garantie(TypeGarantie.INCENDIE, new BigDecimal("50000"), new BigDecimal("500")));
            contrats.creer(c);
        }
    }
}
