package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.application.port.out.LegislacionConsolidadaPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

@Configuration
class BoeClientConfig {

    @Bean
    LegislacionConsolidadaPort legislacionConsolidadaPort(
            RestClient.Builder builder,
            @Value("${opo.boe.base-url}") String baseUrl,
            @Value("${opo.boe.user-agent}") String userAgent) {
        var restClient = builder.baseUrl(baseUrl).defaultHeader(HttpHeaders.USER_AGENT, userAgent).build();
        return new BoeRestClient(restClient, new BoeXmlParser());
    }
}
