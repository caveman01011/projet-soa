package tn.assurance.contrat.service;

import java.time.LocalDate;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.contrat.model.Contrat;
import tn.assurance.contrat.model.Garantie;
import tn.assurance.contrat.model.StatutContrat;

@ApplicationScoped
@Transactional
public class ContratService {

    @PersistenceContext
    EntityManager em;

    public List<Contrat> lister(Long clientId) {
        if (clientId == null) {
            return em.createQuery("select c from Contrat c order by c.id", Contrat.class).getResultList();
        }
        return em.createQuery("select c from Contrat c where c.clientId = :clientId order by c.id", Contrat.class)
                .setParameter("clientId", clientId)
                .getResultList();
    }

    public Contrat trouver(Long id) {
        Contrat c = em.find(Contrat.class, id);
        if (c == null) {
            throw ApiException.introuvable("CONTRAT_INTROUVABLE", "Contrat " + id + " introuvable");
        }
        return c;
    }

    public Contrat creer(Contrat contrat) {
        verifierDates(contrat.getDateDebut(), contrat.getDateFin());
        verifierTypesUniques(contrat.getGaranties());
        em.persist(contrat);
        contrat.setNumero(String.format("CTR-%05d", contrat.getId()));
        return contrat;
    }

    /** Met à jour les dates, le statut et les garanties. Une garantie absente de la liste n'est pas touchée. */
    public Contrat modifier(Long id, LocalDate debut, LocalDate fin, StatutContrat statut, List<Garantie> garanties) {
        verifierDates(debut, fin);
        verifierTypesUniques(garanties);
        Contrat contrat = trouver(id);
        contrat.setDateDebut(debut);
        contrat.setDateFin(fin);
        contrat.setStatut(statut);
        for (Garantie voulue : garanties) {
            Garantie actuelle = contrat.garantie(voulue.getType());
            if (actuelle == null) {
                contrat.ajouterGarantie(voulue);
                continue;
            }
            em.refresh(actuelle, LockModeType.PESSIMISTIC_WRITE);
            if (voulue.getPlafond().compareTo(ReservationService.montantEngage(em, actuelle)) < 0) {
                throw ApiException.conflit("PLAFOND_INSUFFISANT",
                        "Le plafond " + voulue.getType() + " serait inférieur au montant déjà engagé");
            }
            actuelle.setPlafond(voulue.getPlafond());
            actuelle.setFranchise(voulue.getFranchise());
        }
        em.flush();
        return contrat;
    }

    public void supprimer(Long id) {
        Contrat contrat = trouver(id);
        Long reservations = em.createQuery(
                "select count(r) from Reservation r where r.garantie.contrat.id = :id", Long.class)
                .setParameter("id", id).getSingleResult();
        if (reservations > 0) {
            throw ApiException.conflit("CONTRAT_UTILISE",
                    "Ce contrat a déjà servi à une indemnisation : résiliez-le au lieu de le supprimer");
        }
        em.remove(contrat);
    }

    private static void verifierDates(LocalDate debut, LocalDate fin) {
        if (!fin.isAfter(debut)) {
            throw ApiException.requeteInvalide("DATES_INVALIDES", "dateFin doit être après dateDebut");
        }
    }

    private static void verifierTypesUniques(List<Garantie> garanties) {
        if (garanties.stream().map(Garantie::getType).distinct().count() != garanties.size()) {
            throw ApiException.requeteInvalide("GARANTIE_EN_DOUBLE", "Chaque type de garantie ne peut apparaître qu'une fois");
        }
    }
}
