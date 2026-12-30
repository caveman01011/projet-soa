package tn.assurance.sinistre.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * Événement à publier (patron « outbox »). Il est écrit dans la même transaction que le statut INDEMNISE,
 * donc il ne peut pas se perdre si RabbitMQ est arrêté à ce moment-là.
 */
@Entity
public class EvenementSortant {

    @Id
    private String eventId;

    @Column(nullable = false, length = 2000)
    private String contenu;

    @Column(nullable = false)
    private boolean publie;

    @Column(nullable = false)
    private LocalDateTime date = LocalDateTime.now();

    protected EvenementSortant() {
    }

    public EvenementSortant(String eventId, String contenu) {
        this.eventId = eventId;
        this.contenu = contenu;
    }

    public String getEventId() {
        return eventId;
    }

    public String getContenu() {
        return contenu;
    }

    public void marquerPublie() {
        publie = true;
    }
}
