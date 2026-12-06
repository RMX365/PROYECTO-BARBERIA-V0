package util;

import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;

/**
 * Genera y verifica hashes de contraseña con PBKDF2 y sal aleatoria.
 */
public final class ClaveUtil {

    private ClaveUtil() {
    }
    private static final int ITER = 600000;

    private static byte[] derivar(String clave, byte[] sal, int iter) {
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, iter, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }

    // Formato guardado: iteraciones:sal(Base64):hash(Base64). Sal aleatoria de 16 bytes.
    public static String hash(String clave) {
        if (clave == null || clave.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        return ITER + ":" + Base64.getEncoder().encodeToString(sal) + ":" + Base64.getEncoder().encodeToString(derivar(clave, sal, ITER));
    }

    public static boolean verificar(String clave, String hash) {
        if (clave == null || hash == null) {
            return false;
        }
        try {
            String[] p = hash.split(":");
            int iter = Integer.parseInt(p[0]);
            if (iter != ITER) {
                return false;
            }
            return MessageDigest.isEqual(Base64.getDecoder().decode(p[2]), derivar(clave, Base64.getDecoder().decode(p[1]), iter));
        } catch (RuntimeException e) {
            return false;
        }
    }
}
