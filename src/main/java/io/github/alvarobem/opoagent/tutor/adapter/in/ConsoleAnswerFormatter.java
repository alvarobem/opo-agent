package io.github.alvarobem.opoagent.tutor.adapter.in;

import io.github.alvarobem.opoagent.tutor.application.result.AskQuestionResult;

import java.util.stream.Collectors;

/** Renders a result for the console. User-facing text is Spanish. */
final class ConsoleAnswerFormatter {

    static final String LEGAL_NOTICE =
            "Aviso: los textos consolidados son informativos, no tienen valor juridico autentico.";

    static final String ABSTENTION = "no lo sé";

    private ConsoleAnswerFormatter() {
    }

    static String format(AskQuestionResult result) {
        return switch (result) {
            case AskQuestionResult.Cited cited -> {
                String citations = cited.sources().stream()
                        .map(ConsoleAnswerFormatter::formatSource)
                        .collect(Collectors.joining("\n"));
                yield cited.answer() + "\n\nFuentes:\n" + citations + "\n\n" + LEGAL_NOTICE;
            }
            case AskQuestionResult.Abstained abstained -> ABSTENTION;
            case AskQuestionResult.Rejected rejected ->
                    "No puedo mostrar una respuesta verificada (" + rejected.reason() + ").";
        };
    }

    private static String formatSource(AskQuestionResult.Source source) {
        return "- " + source.norm() + ", art. " + source.article() + " (version " + source.versionDate()
                + ", " + source.boeId() + ")";
    }
}
