package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import io.github.alvarobem.opoagent.tutor.adapter.out.ai.dto.CitedAnswerDto;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AnswerGeneratorConfig {

    @Bean
    BeanOutputConverter<CitedAnswerDto> citedAnswerConverter() {
        return new BeanOutputConverter<>(CitedAnswerDto.class);
    }
}
