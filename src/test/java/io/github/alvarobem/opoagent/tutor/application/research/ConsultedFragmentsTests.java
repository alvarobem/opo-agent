package io.github.alvarobem.opoagent.tutor.application.research;

import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ArticleSource;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConsultedFragmentsTests {

    private static final LocalDate DATE = LocalDate.of(2015, 10, 2);

    private static Hit hit(String article, int position, String text) {
        return new Hit("Ley 39/2015", article, DATE, "BOE-A-2015-10565", text, position, 0.5);
    }

    @Test
    void whatTheToolsAddIsReadBackAsAssembledArticles() {
        var consulted = new ConsultedFragments();

        consulted.add(List.of(hit("30", 1, "2. meses")));
        consulted.add(List.of(hit("30", 0, "1. días")));

        assertThat(consulted.articles()).containsExactly(new Article(
                new ArticleSource(new ArticleRef("Ley 39/2015", "30"), DATE, "BOE-A-2015-10565"),
                "1. días\n2. meses"));
    }

    @Test
    void theToolContextGivesBackTheSameCollector() {
        var consulted = new ConsultedFragments();

        assertThat(ConsultedFragments.from(consulted.toContext())).isSameAs(consulted);
    }

    @Test
    void aToolContextWithoutCollectorIsAnError() {
        assertThatThrownBy(() -> ConsultedFragments.from(Map.of())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void concurrentAddsLoseNothing() throws Exception {
        var consulted = new ConsultedFragments();
        int threads = 8;
        int perThread = 100;
        try (var executor = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var start = new java.util.concurrent.CountDownLatch(1);
            var futures = new java.util.ArrayList<java.util.concurrent.Future<?>>();
            for (int t = 0; t < threads; t++) {
                int thread = t;
                futures.add(executor.submit(() -> {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        consulted.add(List.of(hit("A" + thread, i, "t")));
                    }
                    return null;
                }));
            }
            start.countDown();
            for (var future : futures) {
                future.get();
            }
        }

        // Every (article, position) pair is distinct, so assembled text has one line per added fragment.
        long lines = consulted.articles().stream().mapToLong(a -> a.text().lines().count()).sum();
        assertThat(consulted.articles()).hasSize(threads);
        assertThat(lines).isEqualTo((long) threads * perThread);
    }
}
