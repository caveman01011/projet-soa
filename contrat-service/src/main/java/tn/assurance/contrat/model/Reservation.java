package tn.assurance.contrat.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** Part du plafond mise de côté pour une indemnisation en cours. */
@Entity
public class Reservation {

    /** Référence de la tentative d'indemnisation : la clé primaire interdit les doublons. */
    @Id
    private String reference;

    @ManyToOne(optional = false)
    private Garantie garantie;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReservation statut = StatutReservation.RESERVEE;

    protected Reservation() {
    }

    public Reservation(String reference, Garantie garantie, BigDecimal montant) {
        this.reference = reference;
        this.garantie = garantie;
        this.montant = montant;
    }

    public String getReference() {
        return reference;
    }

    public Garantie getGarantie() {
        return garantie;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public StatutReservation getStatut() {
        return statut;
    }

    public void setStatut(StatutReservation statut) {
        this.statut = statut;
    }
}
