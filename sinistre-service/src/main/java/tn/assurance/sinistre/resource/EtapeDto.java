package tn.assurance.sinistre.resource;

import java.time.LocalDateTime;

import tn.assurance.sinistre.model.Etape;
import tn.assurance.sinistre.model.SagaEtape;
import tn.assurance.sinistre.model.StatutEtape;

public class EtapeDto {

    public String reference;
    public Etape etape;
    public StatutEtape statut;
    public int tentatives;
    public String detail;
    public LocalDateTime date;

    static EtapeDto depuis(SagaEtape e) {
        EtapeDto dto = new EtapeDto();
        dto.reference = e.getReference();
        dto.etape = e.getEtape();
        dto.statut = e.getStatut();
        dto.tentatives = e.getTentatives();
        dto.detail = e.getDetail();
        dto.date = e.getDate();
        return dto;
    }
}
