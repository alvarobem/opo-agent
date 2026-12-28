package io.github.alvarobem.opoagent.tutor.adapter.in;

import io.github.alvarobem.opoagent.tutor.domain.AnswerOutcome;
import io.github.alvarobem.opoagent.tutor.domain.Citation;

import java.util.stream.Collectors;

/** Renders an outcome for the console. User-facing text is Spanish. */
final class ConsoleAnswerFormatter {

    static final String LEGAL_NOTICE =
            "Aviso: los textos consolidados son informativos, no tienen valor juridico autentico.";

    static final String ABSTENTION = "no lo sé";

    private ConsoleAnswerFormatter() {
    }

    static String format(AnswerOutcome outcome) {
        return switch (outcome) {
            case AnswerOutcome.Cited cited -> {
                String citations = cited.answer().citations().stream()
                        .map(ConsoleAnswerFormatter::formatCitation)
                        .collect(Collectors.joining("\n"));
                yield cited.answer().text() + "\n\nFuentes:\n" + citations + "\n\n" + LEGAL_NOTICE;
            }
            case AnswerOutcome.Abstained abstained -> ABSTENTION;
            case AnswerOutcome.Rejected rejected ->
                    "No puedo mostrar una respuesta verificada (" + rejected.reason() + ").";
        };
    }

    private static String formatCitation(Citation c) {
        return "- " + c.ref().norma() + ", art. " + c.ref().articulo() + " (version " + c.versionDate()
                + ", " + c.boeId() + ")";
    }
}
