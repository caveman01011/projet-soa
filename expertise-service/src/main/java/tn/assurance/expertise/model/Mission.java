package tn.assurance.expertise.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Mission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long sinistreId;

    /** Copie du type et de la description, pour que l'expert n'ait pas besoin d'accéder au sinistre. */
    private String typeSinistre;

    @Column(length = 2000)
    private String description;

    @ManyToOne(optional = false)
    private Expert expert;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutMission statut = StatutMission.ASSIGNEE;

    @Column(precision = 15, scale = 3)
    private BigDecimal montantEstime;

    @Column(length = 4000)
    private String rapport;

    private LocalDate dateRapport;

    protected Mission() {
    }

    public Mission(Long sinistreId, String typeSinistre, String description, Expert expert) {
        this.sinistreId = sinistreId;
        this.typeSinistre = typeSinistre;
        this.description = description;
        this.expert = expert;
    }

    public void deposerRapport(BigDecimal montant, String texte) {
        this.montantEstime = montant;
        this.rapport = texte;
        this.dateRapport = LocalDate.now();
        this.statut = StatutMission.TERMINEE;
    }

    public void annuler() {
        this.statut = StatutMission.ANNULEE;
    }

    public Long getId() {
        return id;
    }

    public Long getSinistreId() {
        return sinistreId;
    }

    public String getTypeSinistre() {
        return typeSinistre;
    }

    public String getDescription() {
        return description;
    }

    public Expert getExpert() {
        return expert;
    }

    public StatutMission getStatut() {
        return statut;
    }

    public BigDecimal getMontantEstime() {
        return montantEstime;
    }

    public String getRapport() {
        return rapport;
    }

    public LocalDate getDateRapport() {
        return dateRapport;
    }
}
