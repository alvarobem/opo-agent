package io.github.alvarobem.opoagent.tutor.domain;

/** What the tool loop does after a model call, decided only from why the model stopped. */
public enum LoopDecision {
    /** The model asked for tools: run them and call the model again. */
    RUN_TOOLS,
    /** The model finished its turn: its text is the final answer. */
    FINISH,
    /** The model stopped for a reason that gives no usable answer: the loop ends with a failure. */
    FAIL
}
