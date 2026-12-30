package tn.assurance.indemnisation.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

@Entity
public class Virement {

    /** Fournie par l'appelant. Étant la clé primaire, elle interdit de payer deux fois la même référence. */
    @Id
    private String reference;

    @Column(nullable = false)
    private String rib;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EtatVirement statut = EtatVirement.EXECUTE;

    @Column(nullable = false)
    private LocalDateTime date = LocalDateTime.now();

    protected Virement() {
    }

    public Virement(String reference, String rib, BigDecimal montant) {
        this.reference = reference;
        this.rib = rib;
        this.montant = montant;
    }

    public String getReference() {
        return reference;
    }

    public String getRib() {
        return rib;
    }

    public EtatVirement getStatut() {
        return statut;
    }

    public void annuler() {
        this.statut = EtatVirement.ANNULE;
    }
}
