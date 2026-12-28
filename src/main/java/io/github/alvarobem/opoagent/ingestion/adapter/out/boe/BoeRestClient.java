package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import io.github.alvarobem.opoagent.ingestion.application.port.out.LegislacionConsolidadaPort;
import io.github.alvarobem.opoagent.ingestion.domain.Bloque;
import io.github.alvarobem.opoagent.ingestion.domain.IndiceNorma;
import io.github.alvarobem.opoagent.ingestion.domain.NormaMetadatos;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * BOE consolidated legislation over HTTP. The HTTP status is checked before the body is parsed, because error
 * bodies are XML whatever {@code Accept} says. Everything is requested as XML so one parser handles every response.
 */
@RequiredArgsConstructor
class BoeRestClient implements LegislacionConsolidadaPort {

    private final RestClient restClient;
    private final BoeXmlParser parser;

    @Override
    public NormaMetadatos metadatos(String normaId) {
        return parser.metadatos(get("/id/{id}/metadatos", normaId));
    }

    @Override
    public IndiceNorma indice(String normaId) {
        return parser.indice(normaId, get("/id/{id}/texto/indice", normaId));
    }

    @Override
    public Bloque bloque(String normaId, String bloqueId) {
        return parser.bloque(get("/id/{id}/texto/bloque/{bloque}", normaId, bloqueId));
    }

    private String get(String path, Object... variables) {
        try {
            var body = restClient.get()
                    .uri(path, variables)
                    .accept(MediaType.APPLICATION_XML)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw failure(response.getStatusCode(), request.getURI().toString());
                    })
                    .body(String.class);
            if (body == null || body.isBlank()) {
                throw new BoeAccessException(Kind.MALFORMED_RESPONSE, "Empty body");
            }
            return body;
        } catch (RestClientException e) {
            throw new BoeAccessException(Kind.UNAVAILABLE, "BOE not reachable: " + e.getMessage(), e);
        }
    }

    private static BoeAccessException failure(HttpStatusCode status, String uri) {
        var kind = status.value() == 404 ? Kind.NOT_FOUND
                : status.is4xxClientError() ? Kind.REJECTED
                : Kind.UNAVAILABLE;
        return new BoeAccessException(kind, "HTTP " + status.value() + " for " + uri);
    }
}
