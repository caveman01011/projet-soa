package tn.assurance.sinistre.appel;

import java.math.BigDecimal;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.GenericType;
import tn.assurance.commun.Config;
import tn.assurance.sinistre.model.TypeSinistre;

@ApplicationScoped
public class ContratClient {

    private static final String SERVICE = "contrat-service";
    private static final GenericType<ReservationDistante> RESERVATION = new GenericType<>() { };

    private final String base = Config.lire("CONTRAT_URL", "http://localhost:8082/api") + "/contrats/";

    @Inject
    AppelRest rest;

    public ContratDistant lire(Long id) {
        return rest.appeler(SERVICE, "GET", base + id, null, new GenericType<ContratDistant>() { });
    }

    /** Retourne le montant réservé, qui peut être inférieur au montant demandé. */
    public BigDecimal reserver(Long contratId, String reference, TypeSinistre type, BigDecimal montant) {
        ReservationDistante demande = new ReservationDistante();
        demande.reference = reference;
        demande.type = type;
        demande.montant = montant;
        return rest.appeler(SERVICE, "POST", base + contratId + "/reservations", demande, RESERVATION).montant;
    }

    public void confirmer(Long contratId, String reference) {
        rest.appeler(SERVICE, "PUT", base + contratId + "/reservations/" + reference, null, RESERVATION);
    }

    public void liberer(Long contratId, String reference) {
        rest.appeler(SERVICE, "DELETE", base + contratId + "/reservations/" + reference, null, RESERVATION);
    }
}
