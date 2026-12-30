package tn.assurance.sinistre.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.sinistre.model.Compensation;
import tn.assurance.sinistre.model.Etape;
import tn.assurance.sinistre.model.EvenementSortant;
import tn.assurance.sinistre.model.SagaEtape;
import tn.assurance.sinistre.model.Sinistre;
import tn.assurance.sinistre.model.StatutEtape;
import tn.assurance.sinistre.model.StatutQuittance;
import tn.assurance.sinistre.model.StatutSinistre;

/**
 * Écritures en base de la saga. Chaque méthode a sa propre transaction (REQUIRES_NEW) :
 * ce qui est noté reste noté même si le serveur s'arrête à l'étape suivante.
 */
@ApplicationScoped
@Transactional(TxType.REQUIRES_NEW)
public class SagaJournal {

    @PersistenceContext
    EntityManager em;

    /** Passe le sinistre à INDEMNISATION_EN_COURS. Le verrou garantit qu'un seul lancement réussit. */
    public void demarrer(Long sinistreId, BigDecimal montant) {
        Sinistre s = verrouiller(sinistreId);
        if (s.getStatut() != StatutSinistre.EN_EXPERTISE && s.getStatut() != StatutSinistre.INDEMNISATION_ECHOUEE) {
            throw ApiException.conflit("STATUT_INCOMPATIBLE", "Indemnisation impossible au statut " + s.getStatut());
        }
        s.setTentative(s.getTentative() + 1);
        s.setReference("SIN-" + s.getId() + "-" + s.getTentative());
        s.setMontantDemande(montant);
        s.setCompensation(Compensation.AUCUNE);
        s.setMotif(null);
        s.setStatut(StatutSinistre.INDEMNISATION_EN_COURS);
        s.setDerniereActivite(LocalDateTime.now());
    }

    public Sinistre lire(Long sinistreId) {
        return em.find(Sinistre.class, sinistreId);
    }

    public void debut(Sinistre s, Etape etape) {
        SagaEtape ligne = trouver(s.getReference(), etape);
        if (ligne == null) {
            ligne = new SagaEtape(s.getId(), s.getReference(), etape);
            ligne.demarrer();
            em.persist(ligne);
        } else {
            ligne.demarrer();
        }
        em.find(Sinistre.class, s.getId()).setDerniereActivite(LocalDateTime.now());
    }

    public void reussite(Sinistre s, Etape etape, String detail) {
        trouver(s.getReference(), etape).changer(StatutEtape.REUSSIE, detail);
    }

    public void echec(Sinistre s, Etape etape, String detail) {
        trouver(s.getReference(), etape).changer(StatutEtape.ECHOUEE, detail);
    }

    public void commencerCompensation(Long sinistreId, Compensation compensation, String motif) {
        Sinistre s = verrouiller(sinistreId);
        s.setCompensation(compensation);
        s.setMotif(motif);
    }

    public void terminerEchec(Long sinistreId) {
        verrouiller(sinistreId).setStatut(StatutSinistre.INDEMNISATION_ECHOUEE);
    }

    /** Le statut final et l'événement à publier sont écrits ensemble. Quittance null : à traiter à la main. */
    public void terminerSucces(Long sinistreId, BigDecimal montant, String quittance) {
        Sinistre s = verrouiller(sinistreId);
        if (s.getStatut() == StatutSinistre.INDEMNISE) {
            return;
        }
        s.setStatut(StatutSinistre.INDEMNISE);
        s.setMontantIndemnise(montant);
        s.setQuittanceNumero(quittance);
        s.setQuittanceStatut(quittance == null ? StatutQuittance.A_TRAITER_MANUELLEMENT : StatutQuittance.GENEREE);

        String eventId = UUID.randomUUID().toString();
        String contenu = Json.createObjectBuilder()
                .add("eventId", eventId)
                .add("sinistreId", s.getId())
                .add("email", s.getClientEmail())
                .add("montant", montant)
                .add("date", LocalDate.now().toString())
                .build().toString();
        em.persist(new EvenementSortant(eventId, contenu));
    }

    public List<SagaEtape> etapes(Long sinistreId) {
        return em.createQuery("select e from SagaEtape e where e.sinistreId = :id order by e.id", SagaEtape.class)
                .setParameter("id", sinistreId).getResultList();
    }

    public List<Long> sagasInterrompues(LocalDateTime limite) {
        return em.createQuery("""
                select s.id from Sinistre s
                where s.statut = :statut and s.derniereActivite < :limite""", Long.class)
                .setParameter("statut", StatutSinistre.INDEMNISATION_EN_COURS)
                .setParameter("limite", limite)
                .getResultList();
    }

    private SagaEtape trouver(String reference, Etape etape) {
        return em.createQuery("select e from SagaEtape e where e.reference = :r and e.etape = :e", SagaEtape.class)
                .setParameter("r", reference).setParameter("e", etape)
                .getResultStream().findFirst().orElse(null);
    }

    private Sinistre verrouiller(Long id) {
        return em.find(Sinistre.class, id, LockModeType.PESSIMISTIC_WRITE);
    }
}
