package tn.assurance.sinistre.model;

/** Ce qu'il faut défaire quand une étape de la saga échoue. */
public enum Compensation {
    AUCUNE, LIBERER, ANNULER_ET_LIBERER
}
