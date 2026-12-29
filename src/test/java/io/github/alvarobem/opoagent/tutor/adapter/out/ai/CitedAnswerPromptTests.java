package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;


import static org.assertj.core.api.Assertions.assertThat;

class CitedAnswerPromptTests {

    private final CitedAnswerPrompt prompt = new CitedAnswerPrompt(new ByteArrayResource("system text".getBytes()));

    @Test
    void theSystemPromptIsTheVersionedFile() {
        assertThat(prompt.system()).isEqualTo("system text");
    }
}
