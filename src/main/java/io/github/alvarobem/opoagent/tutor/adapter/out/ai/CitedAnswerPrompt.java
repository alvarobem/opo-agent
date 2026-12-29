package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** The system prompt sent to the model: the versioned file. The model gets the articles through its tools. */
@Component
@RequiredArgsConstructor
class CitedAnswerPrompt {

    @Value("classpath:prompts/cited-answer-v2.md")
    private final Resource systemPrompt;

    String system() {
        try {
            return systemPrompt.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
