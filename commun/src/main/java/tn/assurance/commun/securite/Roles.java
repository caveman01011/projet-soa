package tn.assurance.commun.securite;

public final class Roles {

    public static final String ASSURE = "ASSURE";
    public static final String EXPERT = "EXPERT";
    public static final String GESTIONNAIRE = "GESTIONNAIRE";
    /** Rôle des appels entre services. Aucun compte utilisateur ne peut l'obtenir. */
    public static final String SYSTEME = "SYSTEME";

    private Roles() {
    }
}
