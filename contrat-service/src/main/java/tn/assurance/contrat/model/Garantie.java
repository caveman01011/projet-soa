package tn.assurance.contrat.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Garantie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Contrat contrat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeGarantie type;

    /** Montant maximal que la garantie peut verser au total. */
    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal plafond;

    /** Total des indemnisations confirmées. */
    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal plafondConsomme = BigDecimal.ZERO;

    /** Part des dégâts qui reste à la charge de l'assuré. */
    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal franchise;

    protected Garantie() {
    }

    public Garantie(TypeGarantie type, BigDecimal plafond, BigDecimal franchise) {
        this.type = type;
        this.plafond = plafond;
        this.franchise = franchise;
    }

    public Long getId() {
        return id;
    }

    public Contrat getContrat() {
        return contrat;
    }

    void setContrat(Contrat contrat) {
        this.contrat = contrat;
    }

    public TypeGarantie getType() {
        return type;
    }

    public BigDecimal getPlafond() {
        return plafond;
    }

    public void setPlafond(BigDecimal plafond) {
        this.plafond = plafond;
    }

    public BigDecimal getPlafondConsomme() {
        return plafondConsomme;
    }

    public void setPlafondConsomme(BigDecimal plafondConsomme) {
        this.plafondConsomme = plafondConsomme;
    }

    public BigDecimal getFranchise() {
        return franchise;
    }

    public void setFranchise(BigDecimal franchise) {
        this.franchise = franchise;
    }
}
