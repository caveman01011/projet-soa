package tn.assurance.notification.service;

import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import tn.assurance.notification.model.Notification;

@ApplicationScoped
@Transactional
public class NotificationService {

    private static final Logger LOG = Logger.getLogger(NotificationService.class.getName());

    @PersistenceContext
    EntityManager em;

    /** Un événement déjà traité est ignoré : RabbitMQ peut livrer deux fois le même message. */
    public void notifier(SinistreIndemnise e) {
        if (em.find(Notification.class, e.eventId) != null) {
            LOG.info("Événement " + e.eventId + " déjà traité, ignoré");
            return;
        }
        Notification n = new Notification(e.eventId, e.email,
                "Votre sinistre n° " + e.sinistreId + " est indemnisé",
                "Bonjour,\n\nUn virement de " + String.format(Locale.FRANCE, "%.3f", e.montant)
                        + " TND a été effectué pour votre sinistre n° "
                        + e.sinistreId + ".\n\nVotre assurance");
        em.persist(n);
        LOG.info("EMAIL SIMULÉ à " + n.getDestinataire() + " : " + n.getSujet());
    }

    /** destinataire null : toutes les notifications. */
    public List<Notification> lister(String destinataire) {
        if (destinataire == null) {
            return em.createQuery("select n from Notification n order by n.date desc", Notification.class)
                    .getResultList();
        }
        return em.createQuery("select n from Notification n where n.destinataire = :d order by n.date desc",
                Notification.class).setParameter("d", destinataire).getResultList();
    }
}
