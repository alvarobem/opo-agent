package io.github.alvarobem.opoagent.rag.config;

import io.github.alvarobem.opoagent.rag.application.service.EmbedFragmentsSettings;
import io.github.alvarobem.opoagent.rag.application.service.IndexFragmentsSettings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Reads the tuning properties. The {@code application} layer may not use Spring beyond {@code @Service}, so
 * its services take these settings and this class builds them.
 */
@Configuration(proxyBeanMethods = false)
class FragmentTuningConfiguration {

    @Bean
    EmbedFragmentsSettings embedFragmentsSettings(@Value("${opo.rag.embedding.batch-size}") int batchSize) {
        return new EmbedFragmentsSettings(batchSize);
    }

    @Bean
    IndexFragmentsSettings indexFragmentsSettings(@Value("${opo.rag.fragment-max-chars}") int maxChars) {
        return new IndexFragmentsSettings(maxChars);
    }
}
