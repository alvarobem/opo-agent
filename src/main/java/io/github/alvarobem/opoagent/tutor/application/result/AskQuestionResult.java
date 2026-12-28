package io.github.alvarobem.opoagent.tutor.application.result;

import java.time.LocalDate;
import java.util.List;

/**
 * What a caller of {@link AskQuestionUseCase} may show: only what the use case decides to expose, never domain
 * types. {@link Cited} always carries its sources (norm, article and the version they come from).
 */
public sealed interface AskQuestionResult {

    /** An answer that passed the checks. */
    record Cited(String answer, List<Source> sources) implements AskQuestionResult {

        public Cited {
            sources = List.copyOf(sources);
        }
    }

    /** The corpus has no support for the question: the answer is "no lo sé". */
    record Abstained() implements AskQuestionResult {
    }

    /** The model's answer failed a check and must not be shown. {@code reason} is for diagnostics. */
    record Rejected(String reason) implements AskQuestionResult {
    }

    record Source(String norm, String article, LocalDate versionDate, String boeId) {
    }
}
