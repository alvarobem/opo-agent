package io.github.alvarobem.opoagent.tutor.adapter.in;

import lombok.RequiredArgsConstructor;
import io.github.alvarobem.opoagent.tutor.application.command.AskQuestionCommand;
import io.github.alvarobem.opoagent.tutor.application.port.in.AskQuestionUseCase;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Chat over stdin (roadmap Q12). Type a question; an empty line or EOF ends the session. */
@Component
@ConditionalOnProperty(name = "opo.chat.console.enabled", havingValue = "true")
@RequiredArgsConstructor
class ChatConsoleRunner implements ApplicationRunner {

    private final AskQuestionUseCase askQuestion;

    @Override
    public void run(ApplicationArguments args) {
        PrintStream out = System.out;
        try (var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            out.print("> ");
            String line;
            while ((line = in.readLine()) != null && !line.isBlank()) {
                out.println(ConsoleAnswerFormatter.format(askQuestion.ask(new AskQuestionCommand(line))));
                out.print("\n> ");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
