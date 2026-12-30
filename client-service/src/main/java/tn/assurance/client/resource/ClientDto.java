package tn.assurance.client.resource;

import tn.assurance.client.model.Role;
import tn.assurance.client.model.Utilisateur;

/** Vue publique d'un compte : le hash du mot de passe n'en sort jamais. */
public class ClientDto {

    public Long id;
    public String nom;
    public String email;
    public Role role;

    public static ClientDto depuis(Utilisateur u) {
        ClientDto dto = new ClientDto();
        dto.id = u.getId();
        dto.nom = u.getNom();
        dto.email = u.getEmail();
        dto.role = u.getRole();
        return dto;
    }
}
