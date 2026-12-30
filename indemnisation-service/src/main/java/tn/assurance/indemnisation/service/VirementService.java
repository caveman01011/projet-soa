package tn.assurance.indemnisation.service;

import java.math.BigDecimal;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import tn.assurance.indemnisation.model.Quittance;
import tn.assurance.indemnisation.model.Virement;

@ApplicationScoped
@Transactional
public class VirementService {

    @PersistenceContext
    EntityManager em;

    /** Retourne le virement, ou null s'il n'existe pas. */
    public Virement trouver(String reference) {
        return em.find(Virement.class, reference);
    }

    public Virement executer(String reference, String rib, BigDecimal montant) {
        Virement v = new Virement(reference, rib, montant);
        em.persist(v);
        return v;
    }

    public Virement annuler(String reference) {
        Virement v = trouver(reference);
        if (v != null) {
            v.annuler();
        }
        return v;
    }

    /** Une seule quittance par virement : un deuxième appel redonne la première. */
    public Quittance genererQuittance(String reference) {
        return em.createQuery("select q from Quittance q where q.reference = :ref", Quittance.class)
                .setParameter("ref", reference)
                .getResultStream().findFirst()
                .orElseGet(() -> {
                    Quittance q = new Quittance("QUI-" + reference, reference);
                    em.persist(q);
                    return q;
                });
    }
}
