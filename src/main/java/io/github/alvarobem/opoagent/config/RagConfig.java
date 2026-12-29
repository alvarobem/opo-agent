package io.github.alvarobem.opoagent.config;

import io.github.alvarobem.opoagent.rag.domain.ReciprocalRankFusion;
import io.github.alvarobem.opoagent.rag.domain.SearchMode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class RagConfig {

    /** One shared instance: it is immutable, so it is safe across threads. {@code k} can be tuned from the eval. */
    @Bean
    ReciprocalRankFusion reciprocalRankFusion(@Value("${opo.rag.rrf-k:60}") int k) {
        return new ReciprocalRankFusion(k);
    }

    @Bean
    SearchMode searchMode(@Value("${opo.rag.search:hybrid}") String mode) {
        return SearchMode.parse(mode);
    }
}
