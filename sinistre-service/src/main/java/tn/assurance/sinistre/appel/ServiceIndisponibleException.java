package tn.assurance.sinistre.appel;

import tn.assurance.commun.erreur.ApiException;

/** Pas de réponse exploitable (panne, délai dépassé, 5xx) : on ne sait pas si l'opération a eu lieu. */
public class ServiceIndisponibleException extends ApiException {

    public ServiceIndisponibleException(String service, Throwable cause) {
        super(500, "SERVICE_INDISPONIBLE", service + " ne répond pas correctement");
        initCause(cause);
    }
}
