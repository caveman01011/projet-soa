package tn.assurance.contrat.resource;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tn.assurance.contrat.model.Reservation;
import tn.assurance.contrat.model.StatutReservation;
import tn.assurance.contrat.model.TypeGarantie;

public class ReservationDto {

    @NotBlank
    public String reference;

    @NotNull
    public TypeGarantie type;

    /** En entrée, le montant demandé ; en réponse, le montant réellement réservé. */
    @NotNull
    @Positive
    public BigDecimal montant;

    /** Rempli en réponse, ignoré en entrée. */
    public StatutReservation statut;

    static ReservationDto depuis(Reservation r) {
        ReservationDto dto = new ReservationDto();
        dto.reference = r.getReference();
        dto.type = r.getGarantie().getType();
        dto.montant = r.getMontant();
        dto.statut = r.getStatut();
        return dto;
    }
}
