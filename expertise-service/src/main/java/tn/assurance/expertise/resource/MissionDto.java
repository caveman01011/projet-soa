package tn.assurance.expertise.resource;

import java.math.BigDecimal;
import java.time.LocalDate;

import tn.assurance.expertise.model.Mission;
import tn.assurance.expertise.model.StatutMission;

public class MissionDto {

    public Long id;
    public Long sinistreId;
    public String typeSinistre;
    public String description;
    public Long expertId;
    public String expertNom;
    public StatutMission statut;
    public BigDecimal montantEstime;
    public String rapport;
    public LocalDate dateRapport;

    static MissionDto depuis(Mission m) {
        MissionDto dto = new MissionDto();
        dto.id = m.getId();
        dto.sinistreId = m.getSinistreId();
        dto.typeSinistre = m.getTypeSinistre();
        dto.description = m.getDescription();
        dto.expertId = m.getExpert().getId();
        dto.expertNom = m.getExpert().getNom();
        dto.statut = m.getStatut();
        dto.montantEstime = m.getMontantEstime();
        dto.rapport = m.getRapport();
        dto.dateRapport = m.getDateRapport();
        return dto;
    }
}
