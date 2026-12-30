package tn.assurance.expertise.resource;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class RapportDto {

    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 3)
    public BigDecimal montantEstime;

    @NotBlank
    @Size(max = 4000)
    public String rapport;
}
