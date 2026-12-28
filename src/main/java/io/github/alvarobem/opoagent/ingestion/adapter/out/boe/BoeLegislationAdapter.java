package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import io.github.alvarobem.opoagent.ingestion.application.port.out.ConsolidatedLegislationPort;
import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.NormIndex;
import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;
import lombok.RequiredArgsConstructor;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;

/**
 * Implements the port over the declarative {@link BoeApi}: translates every HTTP failure into a structured
 * {@link BoeAccessException} (the status is checked by the client before any body is parsed) and parses the body.
 */
@RequiredArgsConstructor
class BoeLegislationAdapter implements ConsolidatedLegislationPort {

    private final BoeApi api;
    private final BoeXmlParser parser;
    private final RequestThrottle throttle;

    @Override
    public NormMetadata metadata(String normId) {
        return parser.metadata(body(() -> api.metadata(normId)));
    }

    @Override
    public NormIndex index(String normId) {
        return parser.index(normId, body(() -> api.index(normId)));
    }

    @Override
    public Block block(String normId, String blockId) {
        return parser.block(body(() -> api.block(normId, blockId)));
    }

    private String body(Supplier<String> call) {
        throttle.beforeRequest();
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
