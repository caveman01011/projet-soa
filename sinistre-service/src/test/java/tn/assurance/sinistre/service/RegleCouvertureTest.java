package tn.assurance.sinistre.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.assurance.sinistre.appel.ContratDistant;
import tn.assurance.sinistre.model.TypeSinistre;

class RegleCouvertureTest {

    private static final LocalDate DEBUT = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    private final ContratDistant contrat = new ContratDistant();

    @BeforeEach
    void preparer() {
        ContratDistant.GarantieDistante accident = new ContratDistant.GarantieDistante();
        accident.type = TypeSinistre.ACCIDENT;
        contrat.statut = "ACTIF";
        contrat.dateDebut = DEBUT;
        contrat.dateFin = FIN;
        contrat.garanties = List.of(accident);
    }

    @Test
    void couvertDuPremierAuDernierJour() {
        assertNull(RegleCouverture.motifDeRefus(contrat, TypeSinistre.ACCIDENT, DEBUT));
        assertNull(RegleCouverture.motifDeRefus(contrat, TypeSinistre.ACCIDENT, FIN));
    }

    @Test
    void refuseHorsPeriode() {
        assertNotNull(RegleCouverture.motifDeRefus(contrat, TypeSinistre.ACCIDENT, DEBUT.minusDays(1)));
        assertNotNull(RegleCouverture.motifDeRefus(contrat, TypeSinistre.ACCIDENT, FIN.plusDays(1)));
    }

    @Test
    void refuseSansLaGarantie() {
        assertNotNull(RegleCouverture.motifDeRefus(contrat, TypeSinistre.VOL, DEBUT));
    }

    @Test
    void refuseSiLeContratNestPasActif() {
        contrat.statut = "RESILIE";
        assertNotNull(RegleCouverture.motifDeRefus(contrat, TypeSinistre.ACCIDENT, DEBUT));
    }
}
