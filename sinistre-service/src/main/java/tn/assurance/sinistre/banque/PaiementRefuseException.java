package tn.assurance.sinistre.banque;

/** La banque a répondu par un refus : aucun argent n'est parti. */
public class PaiementRefuseException extends Exception {

    public PaiementRefuseException(String message) {
        super(message);
    }
}
