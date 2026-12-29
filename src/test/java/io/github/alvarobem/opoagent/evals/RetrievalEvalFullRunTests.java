package io.github.alvarobem.opoagent.evals;

import io.github.alvarobem.opoagent.rag.application.port.in.LookupArticleUseCase;
import io.github.alvarobem.opoagent.rag.application.port.in.SearchFragmentsUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The full run, against the real corpus in the local database (run {@code docker compose up -d} first). Not part of
 * the build; run it with {@code ./mvnw test -Dtest=RetrievalEvalFullRunTests -Deval.full=true}. It prints the report
 * and writes it to {@code target/retrieval-eval-report.txt}. It never calls a model.
 * <p>
 * Compose lets Docker pick the host port, and only {@code spring-boot:run} reads it back. Here, pass it yourself:
 * {@code DB_URL=jdbc:postgresql://localhost:$(docker port opo-agent-postgres-1 5432/tcp | cut -d: -f2)/opo}.
 */
@SpringBootTest
@ActiveProfiles("test")
@EnabledIfSystemProperty(named = "eval.full", matches = "true")
class RetrievalEvalFullRunTests {

    @Autowired
    LookupArticleUseCase lookup;

    @Autowired
    SearchFragmentsUseCase search;

    @Value("${opo.chat.top-k}")
    int topK;

    @Test
    void runsTheDatasetAgainstTheRealCorpus() throws IOException {
        var retriever = new RagRetriever(lookup, search, topK);

        EvalReport report = RetrievalEvaluator.evaluate(
                EvalDatasetReader.read(EvalDatasetReaderTests.DATASET), retriever::retrieve, topK);

        System.out.println(report.toText());
        Files.writeString(Path.of("target/retrieval-eval-report.txt"), report.toText());
    }
}
