package tn.assurance.sinistre.appel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import tn.assurance.sinistre.model.TypeSinistre;

/** Ce que sinistre-service lit dans la réponse de contrat-service. */
public class ContratDistant {

    public Long id;
    public Long clientId;
    public LocalDate dateDebut;
    public LocalDate dateFin;
    public String statut;
    public List<GarantieDistante> garanties;

    public static class GarantieDistante {
        public TypeSinistre type;
        public BigDecimal franchise;
    }

    public GarantieDistante garantie(TypeSinistre type) {
        return garanties.stream().filter(g -> g.type == type).findFirst().orElse(null);
    }
}
