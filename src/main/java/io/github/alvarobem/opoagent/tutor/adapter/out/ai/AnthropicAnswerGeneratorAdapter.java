package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import io.github.alvarobem.opoagent.tutor.adapter.out.ai.dto.CitedAnswerDto;
import io.github.alvarobem.opoagent.tutor.application.port.out.AnswerGeneratorPort;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.FinishReason;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
class AnthropicAnswerGeneratorAdapter implements AnswerGeneratorPort {

    private final ChatClient chatClient;
    private final CitedAnswerPrompt prompt;

    @Override
    public ModelAnswer generate(String question, List<Article> articles) {
        var converter = new BeanOutputConverter<>(CitedAnswerDto.class);
        String format = converter.getFormat();
        String systemPrompt = prompt.system() + "\n\n" + "The output format is " + format + ".";
        ChatResponse  chatResponse = chatClient.prompt().system(systemPrompt)
                .user(prompt.user(question, articles))
                .call().chatResponse();

        FinishReason finishReason = FinishReason.from(chatResponse.getResult().getMetadata().getFinishReason());
        if (finishReason != FinishReason.Known.END_TURN) {
            throw new IllegalStateException("did not finish");
        }

        CitedAnswerDto answerDTO = converter.convert(chatResponse.getResult().getOutput().getText());
        return  answerDTO.toDomain();
    }
}
