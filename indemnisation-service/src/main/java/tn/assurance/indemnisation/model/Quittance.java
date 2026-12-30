package tn.assurance.indemnisation.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Quittance {

    @Id
    private String numero;

    @Column(nullable = false, unique = true)
    private String reference;

    @Column(nullable = false)
    private LocalDate date = LocalDate.now();

    protected Quittance() {
    }

    public Quittance(String numero, String reference) {
        this.numero = numero;
        this.reference = reference;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDate getDate() {
        return date;
    }
}
