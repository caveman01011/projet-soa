package tn.assurance.notification.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Email simulé. */
@Entity
public class Notification {

    /** Identifiant de l'événement : la clé primaire empêche d'envoyer deux fois le même email. */
    @Id
    private String eventId;

    @Column(nullable = false)
    private String destinataire;

    @Column(nullable = false)
    private String sujet;

    @Column(nullable = false, length = 2000)
    private String corps;

    @Column(nullable = false)
    private LocalDateTime date = LocalDateTime.now();

    protected Notification() {
    }

    public Notification(String eventId, String destinataire, String sujet, String corps) {
        this.eventId = eventId;
        this.destinataire = destinataire;
        this.sujet = sujet;
        this.corps = corps;
    }

    public String getEventId() {
        return eventId;
    }

    public String getDestinataire() {
        return destinataire;
    }

    public String getSujet() {
        return sujet;
    }

    public String getCorps() {
        return corps;
    }

    public LocalDateTime getDate() {
        return date;
    }
}
