package io.github.alvarobem.opoagent.tutor.config;

import io.github.alvarobem.opoagent.tutor.adapter.in.tool.ArticleTools;
import io.github.alvarobem.opoagent.tutor.adapter.out.ai.ResearchTools;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Hands the chat tools to the researcher without the two adapters depending on each other. */
@Configuration
class ArticleToolsConfig {

    @Bean
    ResearchTools researchTools(ArticleTools articleTools) {
        return new ResearchTools(List.of(ToolCallbacks.from(articleTools)));
    }
}
