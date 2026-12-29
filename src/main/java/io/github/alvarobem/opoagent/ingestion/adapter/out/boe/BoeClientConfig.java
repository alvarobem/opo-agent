package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.application.port.out.ConsolidatedLegislationPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

@Configuration
class BoeClientConfig {

    @Bean
    BoeXmlParser boeXmlParser() {
        return new BoeXmlParser();
    }

    // Stateful and synchronized: it must stay one shared singleton so BOE requests are spaced globally.
    @Bean
    RequestThrottle boeRequestThrottle(@Value("${opo.boe.min-request-interval}") Duration minRequestInterval) {
        return RequestThrottle.every(minRequestInterval);
    }

    @Bean
    ConsolidatedLegislationPort legislacionConsolidadaPort(
            RestClient.Builder builder,
            @Value("${opo.boe.base-url}") String baseUrl,
            @Value("${opo.boe.user-agent}") String userAgent,
            BoeXmlParser boeXmlParser,
            RequestThrottle boeRequestThrottle) {
        var restClient = builder.baseUrl(baseUrl).defaultHeader(HttpHeaders.USER_AGENT, userAgent).build();
        return new BoeLegislationAdapter(boeApi(restClient), boeXmlParser, boeRequestThrottle);
    }

    static BoeApi boeApi(RestClient restClient) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build()
                .createClient(BoeApi.class);
    }
}
