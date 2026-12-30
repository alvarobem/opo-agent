package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import io.github.alvarobem.opoagent.rag.domain.Fragment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IndexFragmentsServiceTests {

    private static final LocalDate DATE = LocalDate.of(2015, 10, 2);

    private final List<ArticleVersion> corpus = new ArrayList<>();
    private final Map<ArticleVersion, List<Fragment>> stored = new LinkedHashMap<>();
    private final IndexFragmentsService service = serviceWith(100);

    @Test
    void storesTheFragmentsOfEveryVersionAndCountsThem() {
        var short1 = version("a1", "h1", "Artículo 1\ntexto corto");
        var long2 = version("a2", "h2", "Artículo 2\n" + "x".repeat(60) + "\n" + "y".repeat(60));
        corpus.addAll(List.of(short1, long2));

        var result = service.index();

        assertThat(result.versions()).isEqualTo(2);
        assertThat(result.fragments()).isEqualTo(3);
        assertThat(stored.get(short1)).hasSize(1);
        assertThat(stored.get(long2)).hasSize(2);
        assertThat(stored.get(long2)).extracting(Fragment::reference).containsOnly("Ley 39/2015 · Artículo 2");
    }

    @Test
    void anEmptyCorpusIndexesNothing() {
        var result = service.index();

        assertThat(result.versions()).isZero();
        assertThat(result.fragments()).isZero();
        assertThat(stored).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void theSizeLimitMustBePositive(int maxChars) {
        assertThatThrownBy(() -> serviceWith(maxChars)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("maxChars must be positive");
    }

    private IndexFragmentsService serviceWith(int maxChars) {
        return new IndexFragmentsService(() -> corpus, (version, fragments) -> stored.put(version, fragments),
                new IndexFragmentsSettings(maxChars));
    }

    private static ArticleVersion version(String blockId, String hash, String text) {
        var title = "Artículo " + blockId.substring(1);
        return new ArticleVersion("BOE-A-2015-10565", "Ley 39/2015", blockId, title, DATE, "BOE-A-2015-10565",
                hash, Optional.of(DATE), Optional.empty(), text);
    }
}
