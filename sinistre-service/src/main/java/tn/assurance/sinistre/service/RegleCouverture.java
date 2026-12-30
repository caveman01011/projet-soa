package tn.assurance.sinistre.service;

import java.time.LocalDate;

import tn.assurance.sinistre.appel.ContratDistant;
import tn.assurance.sinistre.model.TypeSinistre;

/** Décide si un contrat couvre un sinistre. */
final class RegleCouverture {

    private RegleCouverture() {
    }

    /** Retourne la raison du refus, ou null si le sinistre est couvert. */
    static String motifDeRefus(ContratDistant contrat, TypeSinistre type, LocalDate dateSurvenance) {
        if (!"ACTIF".equals(contrat.statut)) {
            return "Le contrat n'est pas actif";
        }
        if (dateSurvenance.isBefore(contrat.dateDebut) || dateSurvenance.isAfter(contrat.dateFin)) {
            return "La date du sinistre est hors de la période du contrat";
        }
        if (contrat.garantie(type) == null) {
            return "Le contrat ne couvre pas la garantie " + type;
        }
        return null;
    }
}
