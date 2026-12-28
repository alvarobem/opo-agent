package io.github.alvarobem.opoagent.tutor.application.port.out;

import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;

import java.util.List;

/** One call to the LLM that answers a question using only the given articles. */
public interface AnswerGeneratorPort {

    ModelAnswer generate(String question, List<Article> articles);
}
