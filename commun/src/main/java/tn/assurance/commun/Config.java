package tn.assurance.commun;

/** Lecture des variables d'environnement du conteneur. */
public final class Config {

    private Config() {
    }

    public static String lire(String nom, String defaut) {
        String valeur = System.getenv(nom);
        return valeur == null || valeur.isBlank() ? defaut : valeur;
    }
}
