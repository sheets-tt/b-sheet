package tt.sheets.analisis.infrastructure;

import io.micronaut.context.annotation.Requires;
import io.micronaut.context.annotation.Value;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.server.types.files.SystemFile;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;

/**
 * Solo existe con evidencias.local.dir (ambiente de testing): sirve las fotos demo de ese directorio a
 * quien traiga una URL firmada por {@link LocalFirmadorEvidencias}. Es anónimo como una URL firmada de
 * S3: el &lt;img&gt; no manda el token. Cualquier falla responde 404, sin decir por qué.
 */
@Controller
@Requires(property = "evidencias.local.dir")
@Secured(SecurityRule.IS_ANONYMOUS)
class EvidenciasLocalesController {

    static final String RUTA = "/evidencias-locales";

    private final Path dir;
    private final String prefijo;
    private final FirmaLocalEvidencias firma;
    private final Clock reloj = Clock.systemUTC();

    EvidenciasLocalesController(@Value("${evidencias.local.dir}") String dir,
                                @Value("${evidencias.prefijo}") String prefijo,
                                FirmaLocalEvidencias firma) {
        this.dir = Path.of(dir).toAbsolutePath().normalize();
        this.prefijo = prefijo;
        this.firma = firma;
    }

    @Get(RUTA)
    HttpResponse<?> foto(@QueryValue String clave, @QueryValue long expira, @QueryValue String firma) {
        if (!this.firma.valida(clave, expira, firma, reloj.instant()) || !clave.startsWith(prefijo)) {
            return HttpResponse.notFound();
        }
        Path archivo = dir.resolve(clave.substring(prefijo.length())).normalize();
        if (!archivo.startsWith(dir) || !Files.isRegularFile(archivo)) {
            return HttpResponse.notFound();
        }
        return HttpResponse.ok(new SystemFile(archivo.toFile(), tipo(archivo)))
                .header("Cache-Control", "private, max-age=300");
    }

    private static MediaType tipo(Path archivo) {
        String nombre = archivo.getFileName().toString().toLowerCase();
        if (nombre.endsWith(".png")) {
            return MediaType.IMAGE_PNG_TYPE;
        }
        if (nombre.endsWith(".webp")) {
            return MediaType.of("image/webp");
        }
        return MediaType.IMAGE_JPEG_TYPE;
    }
}
