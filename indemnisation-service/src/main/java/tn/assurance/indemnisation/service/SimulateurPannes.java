package tn.assurance.indemnisation.service;

/**
 * Pannes volontaires pour la démonstration, déclenchées par le début du RIB :
 * 000 : bénéficiaire refusé ; 888 : le virement passe mais la réponse arrive trop tard ;
 * 999 : la quittance échoue toujours (comme SIMULER_ECHEC_QUITTANCE=true pour tous les RIB).
 */
public final class SimulateurPannes {

    private static final long LENTEUR_MS = 8_000;

    private SimulateurPannes() {
    }

    public static boolean ribRefuse(String rib) {
        return rib.startsWith("000");
    }

    public static void ralentirSiDemande(String rib) {
        if (rib.startsWith("888")) {
            try {
                Thread.sleep(LENTEUR_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static void echouerQuittanceSiDemande(String rib) {
        if (rib.startsWith("999") || Boolean.parseBoolean(System.getenv("SIMULER_ECHEC_QUITTANCE"))) {
            throw new IllegalStateException("Panne simulée pendant la quittance");
        }
    }
}
