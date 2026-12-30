package tn.assurance.commun.erreur;

/** Forme unique de toutes les réponses d'erreur JSON. */
public class ErreurDto {

    public String code;
    public String message;
    public int status;

    public ErreurDto() {
    }

    public ErreurDto(String code, String message, int status) {
        this.code = code;
        this.message = message;
        this.status = status;
    }
}
