package tn.assurance.sinistre.appel;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.GenericType;
import tn.assurance.commun.Config;
import tn.assurance.sinistre.model.Sinistre;

@ApplicationScoped
public class ExpertiseClient {

    private static final String SERVICE = "expertise-service";

    private final String base = Config.lire("EXPERTISE_URL", "http://localhost:8084/api") + "/missions";

    @Inject
    AppelRest rest;

    public void creerMission(Sinistre s, Long expertId) {
        NouvelleMission m = new NouvelleMission();
        m.sinistreId = s.getId();
        m.expertId = expertId;
        m.typeSinistre = s.getType();
        m.description = s.getDescription();
        rest.appeler(SERVICE, "POST", base, m, new GenericType<MissionDistante>() { });
    }

    /** Montant des dégâts estimé par l'expert, vide tant que le rapport n'est pas déposé. */
    public Optional<BigDecimal> montantEstime(Long sinistreId) {
        List<MissionDistante> missions = rest.appeler(SERVICE, "GET", base + "?sinistreId=" + sinistreId, null,
                new GenericType<List<MissionDistante>>() { });
        return missions.stream()
                .filter(m -> "TERMINEE".equals(m.statut))
                .map(m -> m.montantEstime)
                .findFirst();
    }
}
