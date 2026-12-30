package tn.assurance.client.service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import tn.assurance.client.model.Role;
import tn.assurance.client.model.Utilisateur;
import tn.assurance.commun.erreur.ApiException;
import tn.assurance.commun.securite.JwtService;
import tn.assurance.commun.securite.UtilisateurConnecte;

@ApplicationScoped
@Transactional
public class UtilisateurService {

    public static final Duration DUREE_JETON = Duration.ofHours(2);

    @PersistenceContext
    EntityManager em;

    @Inject
    JwtService jwt;

    public Utilisateur creer(String nom, String email, String motDePasse, Role role) {
        String adresse = normaliser(email);
        verifierEmailLibre(adresse, null);
        Utilisateur u = new Utilisateur(nom, adresse, MotDePasse.hacher(motDePasse), role);
        em.persist(u);
        return u;
    }

    /** Retourne un JWT, ou une erreur 401 identique que l'email ou le mot de passe soit faux. */
    public String connecter(String email, String motDePasse) {
        Utilisateur u = parEmail(normaliser(email));
        if (u == null || !MotDePasse.verifier(motDePasse, u.getMotDePasseHash())) {
            throw new ApiException(401, "IDENTIFIANTS_INCORRECTS", "Email ou mot de passe incorrect");
        }
        return jwt.creer(new UtilisateurConnecte(u.getId(), u.getNom(), u.getEmail(), u.getRole().name()), DUREE_JETON);
    }

    public List<Utilisateur> lister(Role role) {
        if (role == null) {
            return em.createQuery("select u from Utilisateur u order by u.id", Utilisateur.class).getResultList();
        }
        return em.createQuery("select u from Utilisateur u where u.role = :role order by u.id", Utilisateur.class)
                .setParameter("role", role)
                .getResultList();
    }

    public Utilisateur trouver(Long id) {
        Utilisateur u = em.find(Utilisateur.class, id);
        if (u == null) {
            throw ApiException.introuvable("CLIENT_INTROUVABLE", "Client " + id + " introuvable");
        }
        return u;
    }

    public Utilisateur modifier(Long id, String nom, String email, String motDePasse) {
        Utilisateur u = trouver(id);
        String adresse = normaliser(email);
        verifierEmailLibre(adresse, id);
        u.setNom(nom);
        u.setEmail(adresse);
        if (motDePasse != null) {
            u.setMotDePasseHash(MotDePasse.hacher(motDePasse));
        }
        return u;
    }

    public void supprimer(Long id) {
        em.remove(trouver(id));
    }

    public boolean estVide() {
        return em.createQuery("select count(u) from Utilisateur u", Long.class).getSingleResult() == 0;
    }

    private void verifierEmailLibre(String email, Long idAutorise) {
        Utilisateur existant = parEmail(email);
        if (existant != null && !existant.getId().equals(idAutorise)) {
            throw ApiException.conflit("EMAIL_DEJA_UTILISE", "Un compte existe déjà avec cet email");
        }
    }

    private Utilisateur parEmail(String email) {
        return em.createQuery("select u from Utilisateur u where u.email = :email", Utilisateur.class)
                .setParameter("email", email)
                .getResultStream().findFirst().orElse(null);
    }

    private static String normaliser(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
