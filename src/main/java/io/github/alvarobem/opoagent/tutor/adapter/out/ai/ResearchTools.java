package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import org.springframework.ai.tool.ToolCallback;

import java.util.List;

/**
 * The tools the model may call while it researches. Built outside this package (see {@code ArticleToolsConfig}) so
 * that the outbound adapter does not know the inbound adapter that implements them.
 */
public record ResearchTools(List<ToolCallback> callbacks) {

    public ResearchTools {
        callbacks = List.copyOf(callbacks);
    }
}
