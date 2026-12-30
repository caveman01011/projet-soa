package tn.assurance.client.resource;

import jakarta.validation.constraints.NotBlank;

public class ConnexionDto {

    @NotBlank
    public String email;

    @NotBlank
    public String motDePasse;
}
