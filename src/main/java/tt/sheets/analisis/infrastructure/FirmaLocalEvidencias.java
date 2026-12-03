package tt.sheets.analisis.infrastructure;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

/**
 * HMAC-SHA256 de (clave, expira): hace con las fotos locales lo que la firma SigV4 hace con S3. Sin la
 * firma correcta, o pasada la hora de expiración, {@link EvidenciasLocalesController} responde 404.
 */
final class FirmaLocalEvidencias {

    private final byte[] secreto;

    FirmaLocalEvidencias(String secreto) {
        if (secreto == null || secreto.length() < 32) {
            throw new IllegalArgumentException("evidencias.local.secreto debe tener al menos 32 caracteres");
        }
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
    }

    String firmar(String clave, Instant expira) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            byte[] firma = mac.doFinal((clave + "\n" + expira.getEpochSecond()).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(firma);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    boolean valida(String clave, long expira, String firma, Instant ahora) {
        if (clave == null || firma == null || ahora.getEpochSecond() > expira) {
            return false;
        }
        byte[] esperada = firmar(clave, Instant.ofEpochSecond(expira)).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(esperada, firma.getBytes(StandardCharsets.UTF_8));
    }
}
