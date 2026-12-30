package tn.assurance.sinistre.resource;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RejetDto {

    @NotBlank
    @Size(max = 1000)
    public String motif;
}
