package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import lombok.RequiredArgsConstructor;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/** The text sent to the model: the versioned system prompt and the user message built from the articles. */
@Component
@RequiredArgsConstructor
class CitedAnswerPrompt {

    @Value("classpath:prompts/cited-answer-v1.md")
    private final Resource systemPrompt;

    String system() {
        try {
            return systemPrompt.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    String user(String question, List<Article> articles) {
        String corpus = articles.stream()
                .map(a -> "[" + a.ref().norma() + ", art. " + a.ref().articulo() + "]\n" + a.text())
                .collect(Collectors.joining("\n\n"));
        return "Articles:\n" + corpus + "\n\nQuestion:\n" + question;
    }
}
