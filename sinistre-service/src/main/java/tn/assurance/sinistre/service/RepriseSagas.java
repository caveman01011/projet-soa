package tn.assurance.sinistre.service;

import java.time.LocalDateTime;
import java.util.logging.Logger;

import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;

/** Reprend les sagas arrêtées en route : serveur coupé, ou service distant resté injoignable. */
@Singleton
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class RepriseSagas {

    private static final Logger LOG = Logger.getLogger(RepriseSagas.class.getName());

    /** Plus long que tous les délais d'attente d'une étape, pour ne pas doubler une saga encore active. */
    private static final int SILENCE_SECONDES = 45;

    @Inject
    SagaJournal journal;

    @Inject
    SagaIndemnisation saga;

    @Schedule(hour = "*", minute = "*", second = "*/15", persistent = false)
    void reprendre() {
        for (Long id : journal.sagasInterrompues(LocalDateTime.now().minusSeconds(SILENCE_SECONDES))) {
            LOG.info("Reprise de la saga du sinistre " + id);
            saga.executer(id);
        }
    }
}
