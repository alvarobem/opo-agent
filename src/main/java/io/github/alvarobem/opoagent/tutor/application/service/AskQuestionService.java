package io.github.alvarobem.opoagent.tutor.application.service;

import lombok.RequiredArgsConstructor;
import io.github.alvarobem.opoagent.tutor.application.port.in.AskQuestionUseCase;
import io.github.alvarobem.opoagent.tutor.application.port.out.AnswerGeneratorPort;
import io.github.alvarobem.opoagent.tutor.application.port.out.ArticleSourcePort;
import io.github.alvarobem.opoagent.tutor.domain.AnswerChecker;
import io.github.alvarobem.opoagent.tutor.domain.AnswerOutcome;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.CitedAnswer;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
class AskQuestionService implements AskQuestionUseCase {

    private final ArticleSourcePort articles;
    private final AnswerGeneratorPort generator;

    @Override
    public AnswerOutcome ask(String question) {
        List<Article> given = articles.loadAll();
        ModelAnswer answer = generator.generate(question, given);
        return AnswerChecker.violation(answer, given)
                .<AnswerOutcome>map(AnswerOutcome.Rejected::new)
                .orElseGet(() -> new AnswerOutcome.Cited(CitedAnswer.from(answer, given)));
    }
}
