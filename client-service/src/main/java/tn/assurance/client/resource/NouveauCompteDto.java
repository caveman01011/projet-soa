package tn.assurance.client.resource;

import jakarta.validation.constraints.NotNull;
import tn.assurance.client.model.Role;

/** Compte créé par un gestionnaire, qui choisit le rôle. */
public class NouveauCompteDto extends InscriptionDto {

    @NotNull
    public Role role;
}
