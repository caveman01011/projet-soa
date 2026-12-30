package tn.assurance.sinistre.resource;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ModificationDto {

    @NotBlank
    @Size(max = 2000)
    public String description;

    @NotNull
    @Pattern(regexp = "\\d{20}", message = "doit contenir 20 chiffres")
    public String ribBeneficiaire;
}
