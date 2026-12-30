package tn.assurance.contrat.resource;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import tn.assurance.contrat.model.Contrat;
import tn.assurance.contrat.model.StatutContrat;

public class ContratDto {

    /** id et numero sont attribués par le service. */
    public Long id;
    public String numero;

    @NotNull
    public Long clientId;

    @NotNull
    public LocalDate dateDebut;

    @NotNull
    public LocalDate dateFin;

    /** Facultatif : ACTIF par défaut. */
    public StatutContrat statut;

    @NotEmpty
    public List<@NotNull @Valid GarantieDto> garanties;

    static ContratDto depuis(Contrat c) {
        ContratDto dto = new ContratDto();
        dto.id = c.getId();
        dto.numero = c.getNumero();
        dto.clientId = c.getClientId();
        dto.dateDebut = c.getDateDebut();
        dto.dateFin = c.getDateFin();
        dto.statut = c.getStatut();
        dto.garanties = c.getGaranties().stream().map(GarantieDto::depuis).toList();
        return dto;
    }
}
