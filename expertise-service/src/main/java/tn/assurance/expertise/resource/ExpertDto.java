package tn.assurance.expertise.resource;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.assurance.expertise.model.Expert;

public class ExpertDto {

    public Long id;

    @NotNull
    public Long utilisateurId;

    @NotBlank
    public String nom;

    public String specialite;

    static ExpertDto depuis(Expert e) {
        ExpertDto dto = new ExpertDto();
        dto.id = e.getId();
        dto.utilisateurId = e.getUtilisateurId();
        dto.nom = e.getNom();
        dto.specialite = e.getSpecialite();
        return dto;
    }
}
