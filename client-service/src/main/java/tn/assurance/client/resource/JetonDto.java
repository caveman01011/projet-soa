package tn.assurance.client.resource;

public class JetonDto {

    public String token;
    public String type = "Bearer";
    public long expireDansSecondes;

    public JetonDto() {
    }

    public JetonDto(String token, long expireDansSecondes) {
        this.token = token;
        this.expireDansSecondes = expireDansSecondes;
    }
}
