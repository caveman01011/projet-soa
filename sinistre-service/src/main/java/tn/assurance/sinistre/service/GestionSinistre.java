package tn.assurance.sinistre.service;

import java.math.BigDecimal;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.sinistre.appel.AppelRefuseException;
import tn.assurance.sinistre.appel.ContratClient;
import tn.assurance.sinistre.appel.ContratDistant;
import tn.assurance.sinistre.appel.ExpertiseClient;
import tn.assurance.sinistre.model.Sinistre;

/**
 * Cas d'usage qui appellent d'autres services. Pas de transaction ici :
 * on ne garde pas une transaction ouverte pendant un appel réseau.
 */
@ApplicationScoped
public class GestionSinistre {

    @Inject
    SinistreService sinistres;

    @Inject
    ContratClient contrats;

    @Inject
    ExpertiseClient expertises;

    @Inject
    SagaJournal journal;

    @Inject
    SagaIndemnisation saga;

    public Sinistre declarer(Sinistre s) {
        ContratDistant contrat;
        try {
            contrat = contrats.lire(s.getContratId());
        } catch (AppelRefuseException e) {
            throw contratInvalide(s);
        }
        if (!contrat.clientId.equals(s.getClientId())) {
            // Même réponse que pour un contrat inexistant, pour ne pas révéler les contrats des autres.
            throw contratInvalide(s);
        }
        return sinistres.enregistrer(s, contrat);
    }

    public Sinistre assignerExpert(Long id, Long expertId) {
        Sinistre s = sinistres.trouver(id);
        SinistreService.exigerExpertisePossible(s);
        try {
            expertises.creerMission(s, expertId);
        } catch (AppelRefuseException e) {
            throw new ApiException(e.getStatus(), e.getCode(), e.getMessage());
        }
        return sinistres.passerEnExpertise(id);
    }

    /** Calcule le montant dû, puis lance la saga. Le statut du sinistre retourné donne le résultat. */
    public Sinistre indemniser(Long id) {
        Sinistre s = sinistres.trouver(id);
        SinistreService.exigerIndemnisationPossible(s);
        BigDecimal degats = expertises.montantEstime(id)
                .orElseThrow(() -> ApiException.conflit("RAPPORT_MANQUANT", "L'expert n'a pas encore déposé son rapport"));
        ContratDistant.GarantieDistante garantie = contrats.lire(s.getContratId()).garantie(s.getType());
        if (garantie == null) {
            throw ApiException.conflit("GARANTIE_ABSENTE", "Le contrat ne couvre plus " + s.getType());
        }
        BigDecimal montant = SinistreService.montantDu(degats, garantie.franchise);
        if (montant.signum() <= 0) {
            return sinistres.rejeter(id, "Les dégâts estimés ne dépassent pas la franchise");
        }
        journal.demarrer(id, montant);
        saga.executer(id);
        return sinistres.trouver(id);
    }

    private static ApiException contratInvalide(Sinistre s) {
        return ApiException.requeteInvalide("CONTRAT_INVALIDE", "Contrat " + s.getContratId() + " inconnu pour ce client");
    }
}
