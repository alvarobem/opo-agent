package io.github.alvarobem.opoagent.tutor.adapter.in;

import io.github.alvarobem.opoagent.tutor.application.result.AskQuestionResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConsoleAnswerFormatterTests {

    @Test
    void aCitedAnswerShowsNormArticleVersionBoeAndTheLegalNotice() {
        var cited = new AskQuestionResult.Cited("tres meses", List.of(
                new AskQuestionResult.Source("Ley 39/2015", "21", LocalDate.of(2023, 1, 1), "BOE-A-2015-10565")));

        String text = ConsoleAnswerFormatter.format(cited);

        assertThat(text).contains("tres meses", "Ley 39/2015, art. 21", "2023-01-01", "BOE-A-2015-10565")
                .endsWith(ConsoleAnswerFormatter.LEGAL_NOTICE);
    }

    @Test
    void anAbstentionIsExactlyNoLoSeWithNoCitationAndNoNotice() {
        assertThat(ConsoleAnswerFormatter.format(new AskQuestionResult.Abstained())).isEqualTo("no lo sé");
    }

    @Test
    void aRejectedAnswerNeverShowsTheModelText() {
        String text = ConsoleAnswerFormatter.format(new AskQuestionResult.Rejected("no citations"));

        assertThat(text).contains("no citations");
    }
}
