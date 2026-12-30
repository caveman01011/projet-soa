package tn.assurance.contrat.service;

import jakarta.enterprise.context.ApplicationScoped;
import tn.assurance.commun.Config;
import tn.assurance.commun.erreur.ApiException;

/**
 * Pannes volontaires pour montrer les compensations de la saga pendant la soutenance.
 * Valeurs de départ dans l'environnement, puis modifiables par PUT /api/simulation.
 */
@ApplicationScoped
public class SimulateurPannes {

    private volatile boolean echecReserver = Boolean.parseBoolean(Config.lire("SIMULER_ECHEC_RESERVER", "false"));
    private volatile boolean echecConfirmer = Boolean.parseBoolean(Config.lire("SIMULER_ECHEC_CONFIRMER", "false"));

    public void regler(boolean reserver, boolean confirmer) {
        echecReserver = reserver;
        echecConfirmer = confirmer;
    }

    void avantReserver() {
        if (echecReserver) {
            throw new ApiException(500, "PANNE_SIMULEE", "Panne simulée pendant la réservation");
        }
    }

    void avantConfirmer() {
        if (echecConfirmer) {
            throw new ApiException(500, "PANNE_SIMULEE", "Panne simulée pendant la confirmation");
        }
    }

    public boolean isEchecReserver() {
        return echecReserver;
    }

    public boolean isEchecConfirmer() {
        return echecConfirmer;
    }
}
