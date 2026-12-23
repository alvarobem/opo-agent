package io.github.alvarobem.opoagent.tutor.application.port.out;

import io.github.alvarobem.opoagent.tutor.domain.ModelReply;

/** One call to the LLM. */
public interface ModelCallPort {

    ModelReply ask(String prompt);
}
