package tn.assurance.expertise.service;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.expertise.model.Expert;

@ApplicationScoped
@Transactional
public class ExpertService {

    @PersistenceContext
    EntityManager em;

    public List<Expert> lister() {
        return em.createQuery("select e from Expert e order by e.id", Expert.class).getResultList();
    }

    public Expert creer(Long utilisateurId, String nom, String specialite) {
        boolean existe = !em.createQuery("select e from Expert e where e.utilisateurId = :u", Expert.class)
                .setParameter("u", utilisateurId).getResultList().isEmpty();
        if (existe) {
            throw ApiException.conflit("EXPERT_EXISTANT", "Ce compte est déjà enregistré comme expert");
        }
        Expert expert = new Expert(utilisateurId, nom, specialite);
        em.persist(expert);
        return expert;
    }
}
