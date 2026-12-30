package tn.assurance.client.resource;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ModificationDto {

    @NotBlank
    @Size(max = 100)
    public String nom;

    @NotBlank
    @Email
    @Size(max = 200)
    public String email;

    /** Facultatif : absent, le mot de passe ne change pas. */
    @Size(min = 8, max = 100)
    public String motDePasse;
}
