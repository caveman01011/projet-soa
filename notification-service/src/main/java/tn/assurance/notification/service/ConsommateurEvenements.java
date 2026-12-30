package tn.assurance.notification.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DefaultConsumer;
import com.rabbitmq.client.Envelope;

import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.enterprise.concurrent.ManagedThreadFactory;
import jakarta.inject.Inject;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import jakarta.json.bind.JsonbException;
import tn.assurance.commun.Config;

/** Écoute la file RabbitMQ. Un message n'est acquitté qu'une fois l'email enregistré en base. */
@Singleton
@Startup
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class ConsommateurEvenements {

    private static final Logger LOG = Logger.getLogger(ConsommateurEvenements.class.getName());
    private static final String ECHANGE = "assurance.evenements";
    private static final String CLE = "sinistre.indemnise";
    private static final String FILE = "notification.sinistre-indemnise";

    @Inject
    NotificationService notifications;

    @Resource
    ManagedThreadFactory threads;

    private final Jsonb jsonb = JsonbBuilder.create();
    private Connection connexion;

    /** Vérifie la connexion toutes les 5 secondes, et la (r)établit si RabbitMQ n'était pas disponible. */
    @Schedule(hour = "*", minute = "*", second = "*/5", persistent = false)
    void garderLaConnexion() {
        if (connexion != null && connexion.isOpen()) {
            return;
        }
        try {
            ConnectionFactory fabrique = new ConnectionFactory();
            fabrique.setHost(Config.lire("RABBITMQ_HOST", "localhost"));
            fabrique.setUsername(Config.lire("RABBITMQ_USER", "guest"));
            fabrique.setPassword(Config.lire("RABBITMQ_PASSWORD", "guest"));
            fabrique.setThreadFactory(threads);
            fabrique.setConnectionTimeout(3_000);
            fabrique.setAutomaticRecoveryEnabled(false);
            connexion = fabrique.newConnection("notification-service");
            Channel canal = connexion.createChannel();
            canal.exchangeDeclare(ECHANGE, "topic", true);
            canal.queueDeclare(FILE, true, false, false, null);
            canal.queueBind(FILE, ECHANGE, CLE);
            canal.basicQos(1);
            canal.basicConsume(FILE, false, new Lecteur(canal));
            LOG.info("En écoute sur la file " + FILE);
        } catch (Exception e) {
            LOG.warning("RabbitMQ indisponible, nouvel essai dans 5 s : " + e.getMessage());
            fermer();
        }
    }

    @PreDestroy
    void fermer() {
        if (connexion != null) {
            connexion.abort();
            connexion = null;
        }
    }

    private class Lecteur extends DefaultConsumer {

        Lecteur(Channel canal) {
            super(canal);
        }

        @Override
        public void handleDelivery(String tag, Envelope enveloppe, AMQP.BasicProperties proprietes, byte[] corps)
                throws IOException {
            long numero = enveloppe.getDeliveryTag();
            try {
                notifications.notifier(lire(corps));
                getChannel().basicAck(numero, false);
            } catch (IllegalArgumentException e) {
                LOG.log(Level.SEVERE, "Message illisible, écarté", e);
                getChannel().basicNack(numero, false, false);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Notification impossible, le message retourne dans la file", e);
                attendre();
                getChannel().basicNack(numero, false, true);
            }
        }
    }

    private SinistreIndemnise lire(byte[] corps) {
        try {
            SinistreIndemnise e = jsonb.fromJson(new String(corps, StandardCharsets.UTF_8), SinistreIndemnise.class);
            if (e == null || e.eventId == null || e.email == null || e.montant == null) {
                throw new IllegalArgumentException("Champ obligatoire absent");
            }
            return e;
        } catch (JsonbException e) {
            throw new IllegalArgumentException("JSON invalide", e);
        }
    }

    private static void attendre() {
        try {
            Thread.sleep(2_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
