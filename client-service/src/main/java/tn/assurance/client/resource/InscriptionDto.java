package tn.assurance.client.resource;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class InscriptionDto {

    @NotBlank
    @Size(max = 100)
    public String nom;

    @NotBlank
    @Email
    @Size(max = 200)
    public String email;

    @NotNull
    @Size(min = 8, max = 100)
    public String motDePasse;
}
