package tn.assurance.sinistre.model;

/**
 * DECLARE -> EN_EXPERTISE -> INDEMNISATION_EN_COURS -> INDEMNISE.
 * INDEMNISATION_ECHOUEE peut être relancé. INDEMNISE et REJETE sont définitifs.
 */
public enum StatutSinistre {
    DECLARE, EN_EXPERTISE, INDEMNISATION_EN_COURS, INDEMNISATION_ECHOUEE, INDEMNISE, REJETE
}
