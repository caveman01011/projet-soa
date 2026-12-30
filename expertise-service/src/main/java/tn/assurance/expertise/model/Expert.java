package tn.assurance.expertise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Expert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant du compte EXPERT dans client-service. */
    @Column(nullable = false, unique = true)
    private Long utilisateurId;

    @Column(nullable = false)
    private String nom;

    private String specialite;

    protected Expert() {
    }

    public Expert(Long utilisateurId, String nom, String specialite) {
        this.utilisateurId = utilisateurId;
        this.nom = nom;
        this.specialite = specialite;
    }

    public Long getId() {
        return id;
    }

    public Long getUtilisateurId() {
        return utilisateurId;
    }

    public String getNom() {
        return nom;
    }

    public String getSpecialite() {
        return specialite;
    }
}
