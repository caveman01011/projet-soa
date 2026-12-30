package tn.assurance.expertise.resource;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class NouvelleMissionDto {

    @NotNull
    public Long sinistreId;

    @NotNull
    public Long expertId;

    public String typeSinistre;

    @Size(max = 2000)
    public String description;
}
