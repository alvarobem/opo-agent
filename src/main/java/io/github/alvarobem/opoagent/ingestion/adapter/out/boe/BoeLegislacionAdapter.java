package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import io.github.alvarobem.opoagent.ingestion.application.port.out.LegislacionConsolidadaPort;
import io.github.alvarobem.opoagent.ingestion.domain.Bloque;
import io.github.alvarobem.opoagent.ingestion.domain.IndiceNorma;
import io.github.alvarobem.opoagent.ingestion.domain.NormaMetadatos;
import lombok.RequiredArgsConstructor;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;

/**
 * Implements the port over the declarative {@link BoeApi}: translates every HTTP failure into a structured
 * {@link BoeAccessException} (the status is checked by the client before any body is parsed) and parses the body.
 */
@RequiredArgsConstructor
class BoeLegislacionAdapter implements LegislacionConsolidadaPort {

    private final BoeApi api;
    private final BoeXmlParser parser;

    @Override
    public NormaMetadatos metadatos(String normaId) {
        return parser.metadatos(body(() -> api.metadatos(normaId)));
    }

    @Override
    public IndiceNorma indice(String normaId) {
        return parser.indice(normaId, body(() -> api.indice(normaId)));
    }

    @Override
    public Bloque bloque(String normaId, String bloqueId) {
        return parser.bloque(body(() -> api.bloque(normaId, bloqueId)));
    }

    private static String body(Supplier<String> call) {
        String body;
        try {
            body = call.get();
        } catch (HttpClientErrorException.NotFound e) {
            throw new BoeAccessException(Kind.NOT_FOUND, "HTTP 404", e);
        } catch (HttpClientErrorException e) {
            throw new BoeAccessException(Kind.REJECTED, "HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            // 5xx (HttpServerErrorException), I/O errors and timeouts: all worth retrying later.
            throw new BoeAccessException(Kind.UNAVAILABLE, "BOE not reachable: " + e.getMessage(), e);
        }
        if (body == null || body.isBlank()) {
            throw new BoeAccessException(Kind.MALFORMED_RESPONSE, "Empty body");
        }
        return body;
    }
}
