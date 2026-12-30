package tn.assurance.sinistre.resource;

import java.math.BigDecimal;
import java.time.LocalDate;

import tn.assurance.sinistre.model.Sinistre;
import tn.assurance.sinistre.model.StatutQuittance;
import tn.assurance.sinistre.model.StatutSinistre;
import tn.assurance.sinistre.model.TypeSinistre;

public class SinistreDto {

    public Long id;
    public Long contratId;
    public Long clientId;
    public String clientEmail;
    public TypeSinistre type;
    public LocalDate dateSurvenance;
    public LocalDate dateDeclaration;
    public String description;
    public String ribBeneficiaire;
    public StatutSinistre statut;
    public String motif;
    public BigDecimal montantIndemnise;
    public StatutQuittance quittanceStatut;
    public String quittanceNumero;
    /** Visible du gestionnaire seulement. */
    public Boolean suspect;

    static SinistreDto depuis(Sinistre s, boolean pourGestionnaire) {
        SinistreDto dto = new SinistreDto();
        dto.id = s.getId();
        dto.contratId = s.getContratId();
        dto.clientId = s.getClientId();
        dto.clientEmail = s.getClientEmail();
        dto.type = s.getType();
        dto.dateSurvenance = s.getDateSurvenance();
        dto.dateDeclaration = s.getDateDeclaration();
        dto.description = s.getDescription();
        dto.ribBeneficiaire = s.getRibBeneficiaire();
        dto.statut = s.getStatut();
        dto.motif = s.getMotif();
        dto.montantIndemnise = s.getMontantIndemnise();
        dto.quittanceStatut = s.getQuittanceStatut();
        dto.quittanceNumero = s.getQuittanceNumero();
        dto.suspect = pourGestionnaire ? s.isSuspect() : null;
        return dto;
    }
}
