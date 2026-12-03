package tt.sheets.analisis.infrastructure;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalFirmadorEvidenciasTest {

    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres";
    private static final Instant AHORA = Instant.parse("2026-12-03T12:00:00Z");
    private final FirmaLocalEvidencias firma = new FirmaLocalEvidencias(SECRETO);

    @Test
    void laUrlApuntaAlControladorConClaveExpiraYFirma() {
        var firmador = new LocalFirmadorEvidencias(firma, "/api/", Clock.fixed(AHORA, ZoneOffset.UTC));

        URI url = firmador.firmar("evidencias/e1.jpg", Duration.ofMinutes(5));

        long expira = AHORA.plusSeconds(300).getEpochSecond();
        assertEquals("/api/evidencias-locales?clave=evidencias%2Fe1.jpg&expira=" + expira + "&firma="
                + firma.firmar("evidencias/e1.jpg", Instant.ofEpochSecond(expira)), url.toString());
    }

    @Test
    void unaFirmaVigenteEsValida() {
        long expira = AHORA.plusSeconds(300).getEpochSecond();
        String f = firma.firmar("evidencias/e1.jpg", Instant.ofEpochSecond(expira));

        assertTrue(firma.valida("evidencias/e1.jpg", expira, f, AHORA));
    }

    @Test
    void unaFirmaVencidaNoEsValida() {
        long expira = AHORA.minusSeconds(1).getEpochSecond();
        String f = firma.firmar("evidencias/e1.jpg", Instant.ofEpochSecond(expira));

        assertFalse(firma.valida("evidencias/e1.jpg", expira, f, AHORA));
    }

    @Test
    void cambiarLaClaveOLaExpiracionInvalidaLaFirma() {
        long expira = AHORA.plusSeconds(300).getEpochSecond();
        String f = firma.firmar("evidencias/e1.jpg", Instant.ofEpochSecond(expira));

        assertFalse(firma.valida("evidencias/e3.jpg", expira, f, AHORA));
        assertFalse(firma.valida("evidencias/e1.jpg", expira + 3600, f, AHORA));
    }

    @Test
    void unaFirmaHechaConOtroSecretoNoEsValida() {
        long expira = AHORA.plusSeconds(300).getEpochSecond();
        String ajena = new FirmaLocalEvidencias("otro-secreto-tambien-de-mas-de-32-caracteres")
                .firmar("evidencias/e1.jpg", Instant.ofEpochSecond(expira));

        assertFalse(firma.valida("evidencias/e1.jpg", expira, ajena, AHORA));
    }

    @Test
    void exigeUnSecretoLargo() {
        assertThrows(IllegalArgumentException.class, () -> new FirmaLocalEvidencias("corto"));
        assertThrows(IllegalArgumentException.class, () -> new FirmaLocalEvidencias(null));
    }
}
