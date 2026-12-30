package tn.assurance.indemnisation.service;

import java.math.BigDecimal;

import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;

import jakarta.inject.Inject;
import jakarta.jws.WebService;
import jakarta.xml.ws.Holder;
import tn.assurance.indemnisation.contrat.BeneficiaireInvalideFault;
import tn.assurance.indemnisation.contrat.DetailErreur;
import tn.assurance.indemnisation.contrat.FondsInsuffisantsFault;
import tn.assurance.indemnisation.contrat.IndemnisationPortType;
import tn.assurance.indemnisation.contrat.StatutVirement;
import tn.assurance.indemnisation.contrat.VirementInconnuFault;
import tn.assurance.indemnisation.model.Quittance;
import tn.assurance.indemnisation.model.Virement;

/** Réalise le contrat WSDL. L'interface IndemnisationPortType est générée à partir du WSDL. */
@WebService(
        serviceName = "IndemnisationService",
        portName = "IndemnisationPort",
        targetNamespace = "http://banque.assurance.tn/indemnisation/v1",
        endpointInterface = "tn.assurance.indemnisation.contrat.IndemnisationPortType",
        wsdlLocation = "WEB-INF/wsdl/indemnisation.wsdl")
public class IndemnisationEndpoint implements IndemnisationPortType {

    /** Au-delà, la banque simulée refuse le virement. */
    private static final BigDecimal VIREMENT_MAXIMUM = new BigDecimal("100000");

    @Inject
    VirementService virements;

    @Override
    public StatutVirement ordonnerVirement(String reference, String rib, BigDecimal montant)
            throws BeneficiaireInvalideFault, FondsInsuffisantsFault {
        Virement existant = virements.trouver(reference);
        if (existant != null) {
            return statut(existant);
        }
        if (!rib.matches("\\d{20}") || SimulateurPannes.ribRefuse(rib)) {
            throw new BeneficiaireInvalideFault("Bénéficiaire invalide",
                    detail("BENEFICIAIRE_INVALIDE", "Le RIB du bénéficiaire est refusé par la banque"));
        }
        if (montant.compareTo(VIREMENT_MAXIMUM) > 0) {
            throw new FondsInsuffisantsFault("Fonds insuffisants",
                    detail("FONDS_INSUFFISANTS", "Le compte de l'assureur ne permet pas ce virement"));
        }
        Virement v = virements.executer(reference, rib, montant);
        SimulateurPannes.ralentirSiDemande(rib);
        return statut(v);
    }

    @Override
    public StatutVirement annulerVirement(String reference) throws VirementInconnuFault {
        return statut(exiger(virements.annuler(reference), reference));
    }

    @Override
    public StatutVirement consulterStatut(String reference) throws VirementInconnuFault {
        return statut(exiger(virements.trouver(reference), reference));
    }

    @Override
    public void genererQuittance(String reference, Holder<String> numero, Holder<XMLGregorianCalendar> date)
            throws VirementInconnuFault {
        Virement v = exiger(virements.trouver(reference), reference);
        SimulateurPannes.echouerQuittanceSiDemande(v.getRib());
        Quittance q = virements.genererQuittance(reference);
        numero.value = q.getNumero();
        try {
            date.value = DatatypeFactory.newInstance().newXMLGregorianCalendar(q.getDate().toString());
        } catch (DatatypeConfigurationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Virement exiger(Virement v, String reference) throws VirementInconnuFault {
        if (v == null) {
            throw new VirementInconnuFault("Virement inconnu",
                    detail("VIREMENT_INCONNU", "Aucun virement avec la référence " + reference));
        }
        return v;
    }

    private static StatutVirement statut(Virement v) {
        return StatutVirement.valueOf(v.getStatut().name());
    }

    private static DetailErreur detail(String code, String message) {
        DetailErreur d = new DetailErreur();
        d.setCode(code);
        d.setMessage(message);
        return d;
    }
}
