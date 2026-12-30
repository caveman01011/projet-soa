package tn.assurance.commun.erreur;

/** Erreur métier qui connaît son code HTTP. Non vérifiée, donc elle annule la transaction en cours. */
public class ApiException extends RuntimeException {

    private final int status;
    private final String code;

    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static ApiException requeteInvalide(String code, String message) {
        return new ApiException(400, code, message);
    }

    public static ApiException accesInterdit(String message) {
        return new ApiException(403, "ACCES_INTERDIT", message);
    }

    public static ApiException introuvable(String code, String message) {
        return new ApiException(404, code, message);
    }

    public static ApiException conflit(String code, String message) {
        return new ApiException(409, code, message);
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
