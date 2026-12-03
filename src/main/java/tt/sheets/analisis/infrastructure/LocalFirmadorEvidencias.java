package tt.sheets.analisis.infrastructure;

import tt.sheets.analisis.domain.FirmadorEvidencias;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Adaptador para el ambiente de testing (sin S3): la URL apunta a {@link EvidenciasLocalesController},
 * relativa al mismo origen de la web (por defecto /api, que nginx reenvía al backend).
 */
class LocalFirmadorEvidencias implements FirmadorEvidencias {

    private final FirmaLocalEvidencias firma;
    private final String urlBase;
    private final Clock reloj;

    LocalFirmadorEvidencias(FirmaLocalEvidencias firma, String urlBase, Clock reloj) {
        this.firma = firma;
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.reloj = reloj;
    }

    @Override
    public URI firmar(String clave, Duration vigencia) {
        Instant expira = reloj.instant().plus(vigencia);
        return URI.create(urlBase + EvidenciasLocalesController.RUTA
                + "?clave=" + URLEncoder.encode(clave, StandardCharsets.UTF_8)
                + "&expira=" + expira.getEpochSecond()
                + "&firma=" + firma.firmar(clave, expira));
    }
}
