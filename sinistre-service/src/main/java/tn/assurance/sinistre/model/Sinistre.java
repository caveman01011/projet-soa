package tn.assurance.sinistre.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Sinistre {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long contratId;

    @Column(nullable = false)
    private Long clientId;

    /** Copié du JWT à la déclaration, pour l'email de fin. */
    @Column(nullable = false)
    private String clientEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeSinistre type;

    @Column(nullable = false)
    private LocalDate dateSurvenance;

    @Column(nullable = false)
    private LocalDate dateDeclaration = LocalDate.now();

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 20)
    private String ribBeneficiaire;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutSinistre statut = StatutSinistre.DECLARE;

    /** Raison du rejet ou de l'échec. */
    @Column(length = 1000)
    private String motif;

    /** Déclarations trop rapprochées : à vérifier par le gestionnaire. */
    private boolean suspect;

    /** Numéro de la tentative d'indemnisation. */
    private int tentative;

    /** Référence de la tentative, commune à la réservation et au virement. */
    private String reference;

    /** Dégâts estimés moins la franchise. */
    @Column(precision = 15, scale = 3)
    private BigDecimal montantDemande;

    /** Montant payé. Vide tant que le sinistre n'est pas indemnisé. */
    @Column(precision = 15, scale = 3)
    private BigDecimal montantIndemnise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Compensation compensation = Compensation.AUCUNE;

    @Enumerated(EnumType.STRING)
    private StatutQuittance quittanceStatut;

    private String quittanceNumero;

    /** Dernier signe de vie de la saga ; ancien, il indique un arrêt à reprendre. */
    private LocalDateTime derniereActivite;

    protected Sinistre() {
    }

    public Sinistre(Long contratId, Long clientId, String clientEmail, TypeSinistre type, LocalDate dateSurvenance,
            String description, String ribBeneficiaire) {
        this.contratId = contratId;
        this.clientId = clientId;
        this.clientEmail = clientEmail;
        this.type = type;
        this.dateSurvenance = dateSurvenance;
        this.description = description;
        this.ribBeneficiaire = ribBeneficiaire;
    }

    public Long getId() {
        return id;
    }

    public Long getContratId() {
        return contratId;
    }

    public Long getClientId() {
        return clientId;
    }

    public String getClientEmail() {
        return clientEmail;
    }

    public TypeSinistre getType() {
        return type;
    }

    public LocalDate getDateSurvenance() {
        return dateSurvenance;
    }

    public LocalDate getDateDeclaration() {
        return dateDeclaration;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRibBeneficiaire() {
        return ribBeneficiaire;
    }

    public void setRibBeneficiaire(String ribBeneficiaire) {
        this.ribBeneficiaire = ribBeneficiaire;
    }

    public StatutSinistre getStatut() {
        return statut;
    }

    public void setStatut(StatutSinistre statut) {
        this.statut = statut;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public boolean isSuspect() {
        return suspect;
    }

    public void setSuspect(boolean suspect) {
        this.suspect = suspect;
    }

    public int getTentative() {
        return tentative;
    }

    public void setTentative(int tentative) {
        this.tentative = tentative;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public BigDecimal getMontantDemande() {
        return montantDemande;
    }

    public void setMontantDemande(BigDecimal montantDemande) {
        this.montantDemande = montantDemande;
    }

    public BigDecimal getMontantIndemnise() {
        return montantIndemnise;
    }

    public void setMontantIndemnise(BigDecimal montantIndemnise) {
        this.montantIndemnise = montantIndemnise;
    }

    public Compensation getCompensation() {
        return compensation;
    }

    public void setCompensation(Compensation compensation) {
        this.compensation = compensation;
    }

    public StatutQuittance getQuittanceStatut() {
        return quittanceStatut;
    }

    public void setQuittanceStatut(StatutQuittance quittanceStatut) {
        this.quittanceStatut = quittanceStatut;
    }

    public String getQuittanceNumero() {
        return quittanceNumero;
    }

    public void setQuittanceNumero(String quittanceNumero) {
        this.quittanceNumero = quittanceNumero;
    }

    public LocalDateTime getDerniereActivite() {
        return derniereActivite;
    }

    public void setDerniereActivite(LocalDateTime derniereActivite) {
        this.derniereActivite = derniereActivite;
    }
}
