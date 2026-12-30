package tn.assurance.notification.service;

import java.math.BigDecimal;

/** Contenu JSON de l'événement publié par sinistre-service. */
public class SinistreIndemnise {

    public String eventId;
    public Long sinistreId;
    public String email;
    public BigDecimal montant;
    public String date;
}
