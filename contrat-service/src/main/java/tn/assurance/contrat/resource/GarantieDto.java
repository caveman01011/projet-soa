package tn.assurance.contrat.resource;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import tn.assurance.contrat.model.Garantie;
import tn.assurance.contrat.model.TypeGarantie;

public class GarantieDto {

    @NotNull
    public TypeGarantie type;

    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 3)
    public BigDecimal plafond;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 3)
    public BigDecimal franchise;

    /** Rempli en réponse, ignoré en entrée. */
    public BigDecimal plafondConsomme;

    Garantie versEntite() {
        return new Garantie(type, plafond, franchise);
    }

    static GarantieDto depuis(Garantie g) {
        GarantieDto dto = new GarantieDto();
        dto.type = g.getType();
        dto.plafond = g.getPlafond();
        dto.franchise = g.getFranchise();
        dto.plafondConsomme = g.getPlafondConsomme();
        return dto;
    }
}
