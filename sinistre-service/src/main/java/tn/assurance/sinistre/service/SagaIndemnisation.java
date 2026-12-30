package tn.assurance.sinistre.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tn.assurance.sinistre.appel.AppelRefuseException;
import tn.assurance.sinistre.appel.ContratClient;
import tn.assurance.sinistre.appel.ServiceIndisponibleException;
import tn.assurance.sinistre.banque.BanqueAdapter;
import tn.assurance.sinistre.banque.EtatPaiement;
import tn.assurance.sinistre.banque.PaiementRefuseException;
import tn.assurance.sinistre.model.Compensation;
import tn.assurance.sinistre.model.Etape;
import tn.assurance.sinistre.model.Sinistre;

/**
 * Orchestration du paiement d'un sinistre déjà passé à INDEMNISATION_EN_COURS.
 *
 * <pre>
 * 1. RESERVER le plafond      échec : LIBERER
 * 2. VIREMENT (SOAP)          échec : LIBERER
 * 3. CONFIRMER le plafond     échec : ANNULER_VIREMENT puis LIBERER
 * 4. QUITTANCE (SOAP)         échec : 3 essais, puis traitement manuel signalé
 * 5. INDEMNISE et événement SinistreIndemnise
 * </pre>
 *
 * Il n'y a pas de transaction globale : chaque étape enregistre sa ligne dans SagaJournal.
 * Toutes les opérations distantes acceptent d'être répétées avec la même référence. Reprendre une saga
 * interrompue revient donc à rappeler {@link #executer} : les étapes déjà faites ne sont pas refaites.
 */
@ApplicationScoped
public class SagaIndemnisation {

    private static final Logger LOG = Logger.getLogger(SagaIndemnisation.class.getName());
    private static final int ESSAIS_QUITTANCE = 3;

    @Inject
    SagaJournal journal;

    @Inject
    ContratClient contrats;

    @Inject
    BanqueAdapter banque;

    public void executer(Long sinistreId) {
        Sinistre s = journal.lire(sinistreId);
        try {
            if (s.getCompensation() != Compensation.AUCUNE) {
                compenser(s, s.getCompensation());
            } else {
                avancer(s);
            }
        } catch (ServiceIndisponibleException e) {
            // Résultat inconnu : on ne défait rien au hasard. RepriseSagas rappellera cette méthode.
            LOG.log(Level.WARNING, "Saga " + s.getReference() + " suspendue, elle sera reprise", e);
        }
    }

    private void avancer(Sinistre s) {
        BigDecimal montant = reserver(s);
        if (montant == null || !virer(s, montant) || !confirmer(s)) {
            return;
        }
        String quittance = genererQuittance(s);
        journal.terminerSucces(s.getId(), montant, quittance);
    }

    /** Étape 1. Retourne le montant réservé, ou null si la saga s'arrête ici. */
    private BigDecimal reserver(Sinistre s) {
        journal.debut(s, Etape.RESERVER);
        try {
            BigDecimal montant = contrats.reserver(s.getContratId(), s.getReference(), s.getType(), s.getMontantDemande());
            journal.reussite(s, Etape.RESERVER, tnd(montant) + " réservés");
            return montant;
        } catch (AppelRefuseException | ServiceIndisponibleException e) {
            echouer(s, Etape.RESERVER, "Réservation du plafond impossible : " + e.getMessage(), Compensation.LIBERER);
            return null;
        }
    }

    /** Étape 2. Un délai dépassé n'est pas un échec : l'argent est peut-être parti, donc on interroge la banque. */
    private boolean virer(Sinistre s, BigDecimal montant) {
        journal.debut(s, Etape.VIREMENT);
        EtatPaiement etat;
        try {
            etat = banque.ordonnerVirement(s.getReference(), s.getRibBeneficiaire(), montant);
        } catch (PaiementRefuseException e) {
            echouer(s, Etape.VIREMENT, "Virement refusé : " + e.getMessage(), Compensation.LIBERER);
            return false;
        } catch (ServiceIndisponibleException e) {
            etat = banque.consulterStatut(s.getReference());
        }
        if (etat != EtatPaiement.EXECUTE) {
            echouer(s, Etape.VIREMENT, "Virement non exécuté (" + etat + ")", Compensation.ANNULER_ET_LIBERER);
            return false;
        }
        journal.reussite(s, Etape.VIREMENT, tnd(montant) + " virés");
        return true;
    }

    /** Étape 3. */
    private boolean confirmer(Sinistre s) {
        journal.debut(s, Etape.CONFIRMER);
        try {
            contrats.confirmer(s.getContratId(), s.getReference());
            journal.reussite(s, Etape.CONFIRMER, null);
            return true;
        } catch (AppelRefuseException | ServiceIndisponibleException e) {
            echouer(s, Etape.CONFIRMER, "Confirmation du plafond impossible : " + e.getMessage(),
                    Compensation.ANNULER_ET_LIBERER);
            return false;
        }
    }

    /** Étape 4. L'assuré est déjà payé : un échec ici ne défait rien. Retourne null après 3 échecs. */
    private String genererQuittance(Sinistre s) {
        for (int essai = 1; essai <= ESSAIS_QUITTANCE; essai++) {
            journal.debut(s, Etape.QUITTANCE);
            try {
                String numero = banque.genererQuittance(s.getReference());
                journal.reussite(s, Etape.QUITTANCE, numero);
                return numero;
            } catch (ServiceIndisponibleException e) {
                journal.echec(s, Etape.QUITTANCE, e.getMessage());
            }
        }
        return null;
    }

    private void echouer(Sinistre s, Etape etape, String motif, Compensation compensation) {
        journal.echec(s, etape, motif);
        journal.commencerCompensation(s.getId(), compensation, motif);
        compenser(s, compensation);
    }

    /** Défait dans l'ordre inverse : le plafond n'est rendu qu'une fois le virement annulé. */
    private void compenser(Sinistre s, Compensation compensation) {
        if (compensation == Compensation.ANNULER_ET_LIBERER) {
            journal.debut(s, Etape.ANNULER_VIREMENT);
            EtatPaiement etat = banque.annulerVirement(s.getReference());
            journal.reussite(s, Etape.ANNULER_VIREMENT, etat == EtatPaiement.INCONNU ? "Rien à annuler" : null);
        }
        journal.debut(s, Etape.LIBERER);
        try {
            contrats.liberer(s.getContratId(), s.getReference());
            journal.reussite(s, Etape.LIBERER, null);
        } catch (AppelRefuseException e) {
            if (e.getStatus() != 404) {
                throw new ServiceIndisponibleException("contrat-service", e);
            }
            journal.reussite(s, Etape.LIBERER, "Rien à libérer");
        }
        journal.terminerEchec(s.getId());
    }

    private static String tnd(BigDecimal montant) {
        return String.format(Locale.FRANCE, "%.3f TND", montant);
    }
}
