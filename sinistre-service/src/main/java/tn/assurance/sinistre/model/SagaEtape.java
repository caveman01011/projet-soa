package tn.assurance.sinistre.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Journal de la saga : une ligne par étape et par tentative d'indemnisation. */
@Entity
@Table(name = "saga_etape", uniqueConstraints = @UniqueConstraint(columnNames = {"reference", "etape"}))
public class SagaEtape {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long sinistreId;

    @Column(nullable = false)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Etape etape;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutEtape statut;

    private int tentatives;

    @Column(length = 1000)
    private String detail;

    @Column(nullable = false)
    private LocalDateTime date;

    protected SagaEtape() {
    }

    public SagaEtape(Long sinistreId, String reference, Etape etape) {
        this.sinistreId = sinistreId;
        this.reference = reference;
        this.etape = etape;
    }

    public void demarrer() {
        tentatives++;
        changer(StatutEtape.EN_COURS, null);
    }

    public void changer(StatutEtape nouveau, String nouveauDetail) {
        statut = nouveau;
        detail = nouveauDetail;
        date = LocalDateTime.now();
    }

    public String getReference() {
        return reference;
    }

    public Etape getEtape() {
        return etape;
    }

    public StatutEtape getStatut() {
        return statut;
    }

    public int getTentatives() {
        return tentatives;
    }

    public String getDetail() {
        return detail;
    }

    public LocalDateTime getDate() {
        return date;
    }
}
