package tn.assurance.contrat.service;

import java.math.BigDecimal;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.contrat.model.Garantie;
import tn.assurance.contrat.model.Reservation;
import tn.assurance.contrat.model.StatutReservation;
import tn.assurance.contrat.model.TypeGarantie;

/**
 * Opérations de la saga sur le plafond. Chacune peut être rappelée avec la même référence sans effet double.
 * La ligne Garantie est verrouillée pour que deux sinistres ne prennent pas le même argent.
 */
@ApplicationScoped
@Transactional
public class ReservationService {

    @PersistenceContext
    EntityManager em;

    @Inject
    ContratService contrats;

    @Inject
    SimulateurPannes pannes;

    /** Réserve le montant demandé, ou ce qu'il reste du plafond si c'est moins. */
    public Reservation reserver(Long contratId, String reference, TypeGarantie type, BigDecimal montantDemande) {
        pannes.avantReserver();
        Garantie garantie = contrats.trouver(contratId).garantie(type);
        if (garantie == null) {
            throw ApiException.conflit("GARANTIE_ABSENTE", "Le contrat ne couvre pas " + type);
        }
        em.refresh(garantie, LockModeType.PESSIMISTIC_WRITE);

        Reservation existante = em.find(Reservation.class, reference);
        if (existante != null) {
            if (existante.getStatut() == StatutReservation.LIBEREE) {
                throw ApiException.conflit("RESERVATION_LIBEREE", "La réservation " + reference + " a déjà été libérée");
            }
            return existante;
        }
        BigDecimal restant = garantie.getPlafond().subtract(montantEngage(em, garantie));
        if (restant.signum() <= 0) {
            throw ApiException.conflit("PLAFOND_EPUISE", "Le plafond de la garantie " + type + " est épuisé");
        }
        Reservation reservation = new Reservation(reference, garantie, montantDemande.min(restant));
        em.persist(reservation);
        return reservation;
    }

    public Reservation confirmer(Long contratId, String reference) {
        pannes.avantConfirmer();
        Reservation r = verrouiller(contratId, reference);
        switch (r.getStatut()) {
            case RESERVEE -> {
                Garantie g = r.getGarantie();
                g.setPlafondConsomme(g.getPlafondConsomme().add(r.getMontant()));
                r.setStatut(StatutReservation.CONFIRMEE);
            }
            case CONFIRMEE -> {
                // Appel répété : déjà fait.
            }
            case LIBEREE -> throw ApiException.conflit("RESERVATION_LIBEREE",
                    "La réservation " + reference + " a déjà été libérée");
        }
        return r;
    }

    /** Compensation. Accepte aussi une réservation CONFIRMEE, au cas où la réponse de confirmer s'est perdue. */
    public Reservation liberer(Long contratId, String reference) {
        Reservation r = verrouiller(contratId, reference);
        if (r.getStatut() == StatutReservation.CONFIRMEE) {
            Garantie g = r.getGarantie();
            g.setPlafondConsomme(g.getPlafondConsomme().subtract(r.getMontant()));
        }
        r.setStatut(StatutReservation.LIBEREE);
        return r;
    }

    private Reservation verrouiller(Long contratId, String reference) {
        Reservation r = em.find(Reservation.class, reference);
        if (r == null || !r.getGarantie().getContrat().getId().equals(contratId)) {
            throw ApiException.introuvable("RESERVATION_INTROUVABLE", "Réservation " + reference + " introuvable");
        }
        em.refresh(r.getGarantie(), LockModeType.PESSIMISTIC_WRITE);
        em.refresh(r);
        return r;
    }

    /** Montant déjà consommé, plus les réservations en attente. */
    static BigDecimal montantEngage(EntityManager em, Garantie garantie) {
        BigDecimal reserve = em.createQuery(
                "select coalesce(sum(r.montant), 0) from Reservation r where r.garantie = :g and r.statut = :s",
                BigDecimal.class)
                .setParameter("g", garantie)
                .setParameter("s", StatutReservation.RESERVEE)
                .getSingleResult();
        return garantie.getPlafondConsomme().add(reserve);
    }
}
