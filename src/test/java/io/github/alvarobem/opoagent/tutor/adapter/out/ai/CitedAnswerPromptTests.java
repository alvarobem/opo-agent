package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CitedAnswerPromptTests {

    private final CitedAnswerPrompt prompt = new CitedAnswerPrompt(new ByteArrayResource("system text".getBytes()));

    @Test
    void theSystemPromptIsTheVersionedFile() {
        assertThat(prompt.system()).isEqualTo("system text");
    }

    @Test
    void theUserMessageLabelsEachArticleWithNormAndNumberAndEndsWithTheQuestion() {
        var article = new Article(new ArticleRef("Ley 39/2015", "21"), LocalDate.of(2023, 1, 1), "BOE-A-2015-10565", "body");

        String user = prompt.user("¿plazo?", List.of(article));

        assertThat(user).contains("[Ley 39/2015, art. 21]\nbody").endsWith("Question:\n¿plazo?");
    }
}
