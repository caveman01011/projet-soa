package tn.assurance.sinistre.service;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import tn.assurance.sinistre.model.EvenementSortant;

@ApplicationScoped
@Transactional
public class PublicationEvenements {

    @PersistenceContext
    EntityManager em;

    public List<EvenementSortant> aPublier() {
        return em.createQuery("select e from EvenementSortant e where e.publie = false order by e.date",
                EvenementSortant.class).setMaxResults(50).getResultList();
    }

    public void marquerPublie(String eventId) {
        em.find(EvenementSortant.class, eventId).marquerPublie();
    }
}
