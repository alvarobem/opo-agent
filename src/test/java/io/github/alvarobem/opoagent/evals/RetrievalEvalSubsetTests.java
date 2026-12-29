package io.github.alvarobem.opoagent.evals;

import io.github.alvarobem.opoagent.rag.application.port.in.LookupArticleUseCase;
import io.github.alvarobem.opoagent.rag.application.port.in.SearchFragmentsUseCase;
import io.github.alvarobem.opoagent.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The retrieval eval in CI: the whole dataset against a small recorded corpus (see {@code export-corpus.sql}) in a
 * real PostgreSQL. It never calls a model and never reaches the BOE. The corpus is a subset, so the hit rate here is
 * not the one of the full run: it is a floor that catches a retrieval change that makes things worse.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class RetrievalEvalSubsetTests {

    private static final Path CORPUS = Path.of("src/test/resources/evals/corpus.json");

    /** Hit rate @5 of the full-text baseline on this corpus: 23 of 25 (2026-12-29). Raise it when retrieval improves; never lower it to pass. */
    private static final double FLOOR = 23.0 / 25;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    LookupArticleUseCase lookup;

    @Autowired
    SearchFragmentsUseCase search;

    @Value("${opo.chat.top-k}")
    int topK;

    @BeforeEach
    void loadTheRecordedCorpus() throws IOException {
        jdbc.execute("truncate table fragment restart identity");
        jdbc.update("""
                insert into fragment (norm_boe_id, block_id, publication_date, content_hash, position, reference, text,
                                      in_force_from, in_force_until, norm_name, article, amending_norm_id)
                select norm_boe_id, block_id, publication_date, content_hash, position, reference, text,
                       in_force_from, in_force_until, norm_name, article, amending_norm_id
                from json_populate_recordset(null::fragment, ?::json)
                """, Files.readString(CORPUS));
    }

    @Test
    void theHitRateDoesNotFallBelowTheBaseline() {
        var retriever = new RagRetriever(lookup, search, topK);

        EvalReport report = RetrievalEvaluator.evaluate(
                EvalDatasetReader.read(EvalDatasetReaderTests.DATASET), retriever::retrieve, topK);

        System.out.println(report.toText());
        assertThat(report.overall()).as("hit rate @%d on the recorded corpus", topK).isGreaterThanOrEqualTo(FLOOR);
    }
}
