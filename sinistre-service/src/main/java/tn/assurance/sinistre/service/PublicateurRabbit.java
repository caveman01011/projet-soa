package tn.assurance.sinistre.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.MessageProperties;

import jakarta.annotation.Resource;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.enterprise.concurrent.ManagedThreadFactory;
import jakarta.inject.Inject;
import tn.assurance.commun.Config;
import tn.assurance.sinistre.model.EvenementSortant;

/** Envoie à RabbitMQ les événements en attente. Un événement n'est marqué publié qu'après confirmation. */
@Singleton
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class PublicateurRabbit {

    private static final Logger LOG = Logger.getLogger(PublicateurRabbit.class.getName());
    private static final String ECHANGE = "assurance.evenements";
    private static final String CLE = "sinistre.indemnise";

    @Inject
    PublicationEvenements evenements;

    @Resource
    ManagedThreadFactory threads;

    @Schedule(hour = "*", minute = "*", second = "*/3", persistent = false)
    void publier() {
        List<EvenementSortant> attente = evenements.aPublier();
        if (attente.isEmpty()) {
            return;
        }
        ConnectionFactory fabrique = new ConnectionFactory();
        fabrique.setHost(Config.lire("RABBITMQ_HOST", "localhost"));
        fabrique.setUsername(Config.lire("RABBITMQ_USER", "guest"));
        fabrique.setPassword(Config.lire("RABBITMQ_PASSWORD", "guest"));
        fabrique.setThreadFactory(threads);
        fabrique.setConnectionTimeout(3_000);
        fabrique.setAutomaticRecoveryEnabled(false);
        try (Connection connexion = fabrique.newConnection("sinistre-service");
                Channel canal = connexion.createChannel()) {
            canal.exchangeDeclare(ECHANGE, "topic", true);
            canal.confirmSelect();
            // Message renvoyé : aucune file ne l'attend encore, donc on le gardera pour plus tard.
            AtomicBoolean renvoye = new AtomicBoolean();
            canal.addReturnListener(retour -> renvoye.set(true));
            for (EvenementSortant e : attente) {
                renvoye.set(false);
                canal.basicPublish(ECHANGE, CLE, true, MessageProperties.PERSISTENT_TEXT_PLAIN.builder()
                        .contentType("application/json").messageId(e.getEventId()).build(),
                        e.getContenu().getBytes(StandardCharsets.UTF_8));
                canal.waitForConfirmsOrDie(5_000);
                if (!renvoye.get()) {
                    evenements.marquerPublie(e.getEventId());
                }
            }
        } catch (Exception e) {
            LOG.warning("Publication reportée, RabbitMQ indisponible : " + e.getMessage());
        }
    }
}
