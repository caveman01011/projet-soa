package tn.assurance.sinistre.appel;

/** L'autre service a répondu, et sa réponse est un refus (4xx). L'opération n'a donc pas eu lieu. */
public class AppelRefuseException extends RuntimeException {

    private final int status;
    private final String code;

    public AppelRefuseException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
