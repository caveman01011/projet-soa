package tn.assurance.expertise.service;

import java.math.BigDecimal;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.expertise.model.Expert;
import tn.assurance.expertise.model.Mission;
import tn.assurance.expertise.model.StatutMission;

@ApplicationScoped
@Transactional
public class MissionService {

    @PersistenceContext
    EntityManager em;

    /** Un sinistre n'a qu'une mission active. Rappeler avec le même expert redonne la mission existante. */
    public Mission creer(Long sinistreId, Long expertId, String typeSinistre, String description) {
        Expert expert = em.find(Expert.class, expertId);
        if (expert == null) {
            throw ApiException.requeteInvalide("EXPERT_INCONNU", "Expert " + expertId + " inconnu");
        }
        for (Mission m : lister(sinistreId, null)) {
            if (m.getStatut() == StatutMission.ANNULEE) {
                continue;
            }
            if (m.getStatut() == StatutMission.ASSIGNEE && m.getExpert().getId().equals(expertId)) {
                return m;
            }
            throw ApiException.conflit("MISSION_EXISTANTE", "Ce sinistre a déjà une mission d'expertise");
        }
        Mission mission = new Mission(sinistreId, typeSinistre, description, expert);
        em.persist(mission);
        return mission;
    }

    /** Les deux filtres sont facultatifs. */
    public List<Mission> lister(Long sinistreId, Long utilisateurId) {
        return em.createQuery("""
                select m from Mission m
                where (:sinistreId is null or m.sinistreId = :sinistreId)
                  and (:utilisateurId is null or m.expert.utilisateurId = :utilisateurId)
                order by m.id""", Mission.class)
                .setParameter("sinistreId", sinistreId)
                .setParameter("utilisateurId", utilisateurId)
                .getResultList();
    }

    public Mission trouver(Long id) {
        Mission m = em.find(Mission.class, id);
        if (m == null) {
            throw ApiException.introuvable("MISSION_INTROUVABLE", "Mission " + id + " introuvable");
        }
        return m;
    }

    public Mission deposerRapport(Long id, Long utilisateurId, BigDecimal montantEstime, String rapport) {
        Mission m = trouver(id);
        if (!m.getExpert().getUtilisateurId().equals(utilisateurId)) {
            throw ApiException.accesInterdit("Cette mission est confiée à un autre expert");
        }
        verifierAssignee(m);
        m.deposerRapport(montantEstime, rapport);
        return m;
    }

    public Mission annuler(Long id) {
        Mission m = trouver(id);
        verifierAssignee(m);
        m.annuler();
        return m;
    }

    private void verifierAssignee(Mission m) {
        em.refresh(m, LockModeType.PESSIMISTIC_WRITE);
        if (m.getStatut() != StatutMission.ASSIGNEE) {
            throw ApiException.conflit("MISSION_CLOSE", "La mission est déjà " + m.getStatut());
        }
    }
}
