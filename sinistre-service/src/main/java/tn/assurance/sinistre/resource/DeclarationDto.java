package tn.assurance.sinistre.resource;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.assurance.sinistre.model.TypeSinistre;

public class DeclarationDto {

    @NotNull
    public Long contratId;

    @NotNull
    public TypeSinistre type;

    @NotNull
    @PastOrPresent
    public LocalDate dateSurvenance;

    @NotBlank
    @Size(max = 2000)
    public String description;

    @NotNull
    @Pattern(regexp = "\\d{20}", message = "doit contenir 20 chiffres")
    public String ribBeneficiaire;
}
