package tn.assurance.client.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hachage des mots de passe avec PBKDF2 et un sel aléatoire. Format stocké : iterations:sel:hash. */
public final class MotDePasse {

    private static final int ITERATIONS = 210_000;

    private MotDePasse() {
    }

    public static String hacher(String motDePasse) {
        byte[] sel = new byte[16];
        new SecureRandom().nextBytes(sel);
        Base64.Encoder b64 = Base64.getEncoder();
        return ITERATIONS + ":" + b64.encodeToString(sel) + ":"
                + b64.encodeToString(calculer(motDePasse, sel, ITERATIONS));
    }

    public static boolean verifier(String motDePasse, String stocke) {
        String[] morceaux = stocke.split(":");
        Base64.Decoder b64 = Base64.getDecoder();
        byte[] calcule = calculer(motDePasse, b64.decode(morceaux[1]), Integer.parseInt(morceaux[0]));
        return MessageDigest.isEqual(calcule, b64.decode(morceaux[2]));
    }

    private static byte[] calculer(String motDePasse, byte[] sel, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), sel, iterations, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
