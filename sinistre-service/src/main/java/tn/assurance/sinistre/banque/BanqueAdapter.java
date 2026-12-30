package tn.assurance.sinistre.banque;

import java.math.BigDecimal;
import java.util.Map;

import javax.xml.datatype.XMLGregorianCalendar;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.Holder;
import jakarta.xml.ws.WebServiceException;
import tn.assurance.commun.Config;
import tn.assurance.sinistre.appel.ServiceIndisponibleException;
import tn.assurance.sinistre.banque.contrat.BeneficiaireInvalideFault;
import tn.assurance.sinistre.banque.contrat.FondsInsuffisantsFault;
import tn.assurance.sinistre.banque.contrat.IndemnisationPortType;
import tn.assurance.sinistre.banque.contrat.IndemnisationService;
import tn.assurance.sinistre.banque.contrat.StatutVirement;
import tn.assurance.sinistre.banque.contrat.VirementInconnuFault;

/**
 * Seule classe qui parle SOAP. Elle traduit les fautes du WSDL en types simples,
 * pour que la saga ne dépende pas du système hérité.
 */
@ApplicationScoped
public class BanqueAdapter {

    private static final String SERVICE = "indemnisation-service";
    private static final String DELAI_CONNEXION_MS = "3000";
    private static final String DELAI_REPONSE_MS = "5000";

    private final String url = Config.lire("INDEMNISATION_URL", "http://localhost:8085/indemnisation");

    public EtatPaiement ordonnerVirement(String reference, String rib, BigDecimal montant)
            throws PaiementRefuseException {
        try {
            return etat(port().ordonnerVirement(reference, rib, montant));
        } catch (BeneficiaireInvalideFault e) {
            throw new PaiementRefuseException(e.getFaultInfo().getMessage());
        } catch (FondsInsuffisantsFault e) {
            throw new PaiementRefuseException(e.getFaultInfo().getMessage());
        } catch (WebServiceException e) {
            throw new ServiceIndisponibleException(SERVICE, e);
        }
    }

    public EtatPaiement consulterStatut(String reference) {
        try {
            return etat(port().consulterStatut(reference));
        } catch (VirementInconnuFault e) {
            return EtatPaiement.INCONNU;
        } catch (WebServiceException e) {
            throw new ServiceIndisponibleException(SERVICE, e);
        }
    }

    /** INCONNU : le virement n'avait jamais été enregistré, il n'y a rien à annuler. */
    public EtatPaiement annulerVirement(String reference) {
        try {
            return etat(port().annulerVirement(reference));
        } catch (VirementInconnuFault e) {
            return EtatPaiement.INCONNU;
        } catch (WebServiceException e) {
            throw new ServiceIndisponibleException(SERVICE, e);
        }
    }

    /** Retourne le numéro de la quittance. */
    public String genererQuittance(String reference) {
        Holder<String> numero = new Holder<>();
        try {
            port().genererQuittance(reference, numero, new Holder<XMLGregorianCalendar>());
            return numero.value;
        } catch (VirementInconnuFault | WebServiceException e) {
            throw new ServiceIndisponibleException(SERVICE, e);
        }
    }

    /** Un port par appel : un port JAX-WS n'est pas garanti utilisable par plusieurs threads. */
    private IndemnisationPortType port() {
        IndemnisationPortType port = new IndemnisationService(
                BanqueAdapter.class.getResource("/wsdl/indemnisation.wsdl")).getIndemnisationPort();
        Map<String, Object> contexte = ((BindingProvider) port).getRequestContext();
        contexte.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, url);
        contexte.put("jakarta.xml.ws.client.connectionTimeout", DELAI_CONNEXION_MS);
        contexte.put("jakarta.xml.ws.client.receiveTimeout", DELAI_REPONSE_MS);
        return port;
    }

    private static EtatPaiement etat(StatutVirement statut) {
        return EtatPaiement.valueOf(statut.name());
    }
}
