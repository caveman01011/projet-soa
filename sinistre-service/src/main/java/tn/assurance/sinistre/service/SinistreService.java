package tn.assurance.sinistre.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.sinistre.appel.ContratDistant;
import tn.assurance.sinistre.model.Sinistre;
import tn.assurance.sinistre.model.StatutSinistre;

/** Accès à la base et règles sur les statuts. Aucun appel distant ici. */
@ApplicationScoped
@Transactional
public class SinistreService {

    /** Au-delà de ce nombre de déclarations du même type sur 90 jours, le sinistre est signalé. */
    private static final int DECLARATIONS_NORMALES = 2;

    @PersistenceContext
    EntityManager em;

    /** Un sinistre non couvert est enregistré quand même, au statut REJETE et avec la raison. */
    public Sinistre enregistrer(Sinistre s, ContratDistant contrat) {
        String refus = RegleCouverture.motifDeRefus(contrat, s.getType(), s.getDateSurvenance());
        if (refus != null) {
            s.setStatut(StatutSinistre.REJETE);
            s.setMotif(refus);
        }
        Long recents = em.createQuery("""
                select count(s) from Sinistre s
                where s.clientId = :client and s.type = :type and s.dateDeclaration >= :depuis""", Long.class)
                .setParameter("client", s.getClientId())
                .setParameter("type", s.getType())
                .setParameter("depuis", LocalDate.now().minusDays(90))
                .getSingleResult();
        s.setSuspect(recents >= DECLARATIONS_NORMALES);
        em.persist(s);
        return s;
    }

    public Sinistre trouver(Long id) {
        return exiger(em.find(Sinistre.class, id), id);
    }

    /** clientId et statut sont des filtres facultatifs. */
    public List<Sinistre> lister(Long clientId, StatutSinistre statut, int page, int taille) {
        return filtrer(em.createQuery("select s" + FILTRE + " order by s.id desc", Sinistre.class), clientId, statut)
                .setFirstResult(page * taille)
                .setMaxResults(taille)
                .getResultList();
    }

    public long compter(Long clientId, StatutSinistre statut) {
        return filtrer(em.createQuery("select count(s)" + FILTRE, Long.class), clientId, statut).getSingleResult();
    }

    /** Le RIB reste modifiable après un échec, sinon un RIB refusé bloquerait le dossier. */
    public Sinistre modifier(Long id, String description, String rib) {
        Sinistre s = verrouiller(id);
        exigerStatut(s, "Modification", StatutSinistre.DECLARE, StatutSinistre.INDEMNISATION_ECHOUEE);
        s.setDescription(description);
        s.setRibBeneficiaire(rib);
        return s;
    }

    public void supprimer(Long id) {
        Sinistre s = verrouiller(id);
        exigerStatut(s, "Suppression", StatutSinistre.DECLARE);
        em.remove(s);
    }

    public Sinistre passerEnExpertise(Long id) {
        Sinistre s = verrouiller(id);
        exigerExpertisePossible(s);
        s.setStatut(StatutSinistre.EN_EXPERTISE);
        return s;
    }

    public Sinistre rejeter(Long id, String motif) {
        Sinistre s = verrouiller(id);
        exigerStatut(s, "Rejet", StatutSinistre.DECLARE, StatutSinistre.EN_EXPERTISE);
        s.setStatut(StatutSinistre.REJETE);
        s.setMotif(motif);
        return s;
    }

    /** EN_EXPERTISE est accepté : le gestionnaire peut remplacer une mission annulée. */
    static void exigerExpertisePossible(Sinistre s) {
        exigerStatut(s, "Expertise", StatutSinistre.DECLARE, StatutSinistre.EN_EXPERTISE);
    }

    static void exigerIndemnisationPossible(Sinistre s) {
        exigerStatut(s, "Indemnisation", StatutSinistre.EN_EXPERTISE, StatutSinistre.INDEMNISATION_ECHOUEE);
    }

    private static void exigerStatut(Sinistre s, String action, StatutSinistre... permis) {
        if (!List.of(permis).contains(s.getStatut())) {
            throw ApiException.conflit("STATUT_INCOMPATIBLE", action + " impossible au statut " + s.getStatut());
        }
    }

    private static final String FILTRE = """
             from Sinistre s
            where (:client is null or s.clientId = :client)
              and (:statut is null or s.statut = :statut)""";

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, Long clientId, StatutSinistre statut) {
        return requete.setParameter("client", clientId).setParameter("statut", statut);
    }

    private Sinistre verrouiller(Long id) {
        return exiger(em.find(Sinistre.class, id, LockModeType.PESSIMISTIC_WRITE), id);
    }

    private static Sinistre exiger(Sinistre s, Long id) {
        if (s == null) {
            throw ApiException.introuvable("SINISTRE_INTROUVABLE", "Sinistre " + id + " introuvable");
        }
        return s;
    }

    /** Montant dû avant application du plafond : dégâts moins franchise. */
    static BigDecimal montantDu(BigDecimal degats, BigDecimal franchise) {
        return degats.subtract(franchise);
    }
}
