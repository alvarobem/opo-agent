package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BoeLegislationAdapterTests {

    private static final String BASE = "https://boe.test/api";

    private MockRestServiceServer server;
    private BoeLegislationAdapter client;

    @BeforeEach
    void setUp() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        var restClient = builder.baseUrl(BASE).defaultHeader(HttpHeaders.USER_AGENT, "test-agent").build();
        client = new BoeLegislationAdapter(BoeClientConfig.boeApi(restClient), new BoeXmlParser(),
                new RequestThrottle(java.time.Duration.ZERO, System::nanoTime, pause -> { }));
    }

    @Test
    void fetchesABlockAsXmlWithOurUserAgent() throws IOException {
        server.expect(requestTo(BASE + "/id/BOE-A-1978-31229/texto/bloque/a14"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_XML_VALUE))
                .andExpect(header(HttpHeaders.USER_AGENT, "test-agent"))
                .andRespond(withSuccess(Fixtures.read("bloque-BOE-A-1978-31229-a14.xml"), MediaType.APPLICATION_XML));

        assertThat(client.block("BOE-A-1978-31229", "a14").id()).isEqualTo("a14");
        server.verify();
    }

    @Test
    void fetchesMetadataAndIndex() throws IOException {
        server.expect(requestTo(BASE + "/id/BOE-A-1978-31229/metadatos"))
                .andRespond(withSuccess(Fixtures.read("metadatos-BOE-A-1978-31229.xml"), MediaType.APPLICATION_XML));
        server.expect(requestTo(BASE + "/id/BOE-A-2008-7919/texto/indice"))
                .andRespond(withSuccess(Fixtures.read("indice-BOE-A-2008-7919.xml"), MediaType.APPLICATION_XML));

        assertThat(client.metadata("BOE-A-1978-31229").id()).isEqualTo("BOE-A-1978-31229");
        assertThat(client.index("BOE-A-2008-7919").entries()).hasSize(4);
    }

    @Test
    void a404IsNotFoundAndNotRetryable() throws IOException {
        server.expect(requestTo(BASE + "/id/BOE-A-0000-0/metadatos"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_XML)
                        .body(Fixtures.read("error-404.xml")));

        assertThatThrownBy(() -> client.metadata("BOE-A-0000-0"))
                .isInstanceOfSatisfying(BoeAccessException.class, e -> {
                    assertThat(e.kind()).isEqualTo(Kind.NOT_FOUND);
                    assertThat(e.isRetryable()).isFalse();
                });
    }

    @Test
    void aServerErrorIsUnavailableAndRetryable() {
        server.expect(requestTo(BASE + "/id/BOE-A-1/texto/bloque/a1")).andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        assertThatThrownBy(() -> client.block("BOE-A-1", "a1"))
                .isInstanceOfSatisfying(BoeAccessException.class, e -> {
                    assertThat(e.kind()).isEqualTo(Kind.UNAVAILABLE);
                    assertThat(e.isRetryable()).isTrue();
                });
    }

    @Test
    void aBadRequestIsRejectedAndNotRetryable() {
        server.expect(requestTo(BASE + "/id/BOE-A-1/texto/indice")).andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> client.index("BOE-A-1"))
                .isInstanceOfSatisfying(BoeAccessException.class, e -> {
                    assertThat(e.kind()).isEqualTo(Kind.REJECTED);
                    assertThat(e.isRetryable()).isFalse();
                });
    }

    @Test
    void aNetworkFailureIsUnavailable() {
        server.expect(requestTo(BASE + "/id/BOE-A-1/metadatos"))
                .andRespond(request -> {
                    throw new java.net.SocketTimeoutException("timeout");
                });

        assertThatThrownBy(() -> client.metadata("BOE-A-1"))
                .isInstanceOfSatisfying(BoeAccessException.class,
                        e -> assertThat(e.kind()).isEqualTo(Kind.UNAVAILABLE));
    }

    @Test
    void a200WithAMalformedBodyIsMalformedResponse() {
        server.expect(requestTo(BASE + "/id/BOE-A-1/texto/bloque/a1"))
                .andRespond(withSuccess("<html>maintenance</html>", MediaType.TEXT_HTML));

        assertThatThrownBy(() -> client.block("BOE-A-1", "a1"))
                .isInstanceOfSatisfying(BoeAccessException.class,
                        e -> assertThat(e.kind()).isEqualTo(Kind.MALFORMED_RESPONSE));
    }
}
