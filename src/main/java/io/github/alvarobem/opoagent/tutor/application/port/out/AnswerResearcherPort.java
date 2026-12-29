package io.github.alvarobem.opoagent.tutor.application.port.out;

import io.github.alvarobem.opoagent.tutor.domain.ResearchedAnswer;

/**
 * One run of the model with its search tools: it decides what to look up, as many times as it needs, and answers.
 * Returns the claim together with every article its tools gave it.
 */
public interface AnswerResearcherPort {

    ResearchedAnswer research(String question);
}
