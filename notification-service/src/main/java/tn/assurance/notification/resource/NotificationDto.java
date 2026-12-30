package tn.assurance.notification.resource;

import java.time.LocalDateTime;

import tn.assurance.notification.model.Notification;

public class NotificationDto {

    public String eventId;
    public String destinataire;
    public String sujet;
    public String corps;
    public LocalDateTime date;

    static NotificationDto depuis(Notification n) {
        NotificationDto dto = new NotificationDto();
        dto.eventId = n.getEventId();
        dto.destinataire = n.getDestinataire();
        dto.sujet = n.getSujet();
        dto.corps = n.getCorps();
        dto.date = n.getDate();
        return dto;
    }
}
