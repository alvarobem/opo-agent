package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.ArticleLookupPort;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentStorePort;
import io.github.alvarobem.opoagent.rag.domain.ArticleReference;
import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import io.github.alvarobem.opoagent.rag.domain.Fragment;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import io.github.alvarobem.opoagent.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class JdbcArticleLookupAdapterTests {

    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);
    private static final LocalDate D2020 = LocalDate.of(2020, 1, 1);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);
    private static final ArticleReference LPAC_122 = new ArticleReference("Ley 39/2015", "122");

    @Autowired
    FragmentStorePort store;

    @Autowired
    ArticleLookupPort lookup;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void cleanTable() {
        jdbc.execute("truncate table fragment restart identity");
    }

    @Test
    void returnsEveryFragmentOfTheArticleInPositionOrderWithItsCitationFields() {
        index("Ley 39/2015, de 1 de octubre.", "a122", "Artículo 122", "h1", Optional.of(D2015), Optional.empty(),
                "Artículo 122. Plazos.", "2. Segundo apartado.", "3. Tercer apartado.");

        var hits = lookup.find(LPAC_122, TODAY);

        assertThat(hits).extracting(RetrievedFragment::position).containsExactly(0, 1, 2);
        assertThat(hits).extracting(RetrievedFragment::text)
                .containsExactly("Artículo 122. Plazos.", "2. Segundo apartado.", "3. Tercer apartado.");
        var first = hits.getFirst();
        assertThat(first.norm()).isEqualTo("Ley 39/2015");
        assertThat(first.article()).isEqualTo("122");
        assertThat(first.versionDate()).isEqualTo(D2015);
        assertThat(first.boeId()).isEqualTo("BOE-A-2015-10565");
    }

    @Test
    void anotherArticleOrAnotherNormIsNotReturned() {
        index("Ley 39/2015, de 1 de octubre.", "a121", "Artículo 121", "h1", Optional.of(D2015), Optional.empty(),
                "Artículo 121.");
        index("Ley 40/2015, de 1 de octubre.", "a122", "Artículo 122", "h2", Optional.of(D2015), Optional.empty(),
                "Artículo 122 de la otra ley.");

        assertThat(lookup.find(LPAC_122, TODAY)).isEmpty();
    }

    @Test
    void anArticleWithBisIsNotTheArticleWithoutIt() {
        index("Ley 39/2015, de 1 de octubre.", "a30", "Artículo 30", "h1", Optional.of(D2015), Optional.empty(),
                "Artículo 30.");
        index("Ley 39/2015, de 1 de octubre.", "a30bis", "Artículo 30 bis", "h2", Optional.of(D2015),
                Optional.empty(), "Artículo 30 bis.");

        var bis = lookup.find(new ArticleReference("Ley 39/2015", "30 bis"), TODAY);
        var plain = lookup.find(new ArticleReference("Ley 39/2015", "30"), TODAY);

        assertThat(bis).extracting(RetrievedFragment::text).containsExactly("Artículo 30 bis.");
        assertThat(plain).extracting(RetrievedFragment::text).containsExactly("Artículo 30.");
    }

    @Test
    void ignoresTheCaseOfTheReference() {
        index("Ley 39/2015, de 1 de octubre.", "a30bis", "Artículo 30 bis", "h1", Optional.of(D2015),
                Optional.empty(), "Artículo 30 bis.");

        assertThat(lookup.find(new ArticleReference("LEY 39/2015", "30 BIS"), TODAY)).hasSize(1);
    }

    @Test
    void onlyTheVersionInForceOnTheDateIsReturned() {
        index("Ley 39/2015, de 1 de octubre.", "a122", "Artículo 122", "old", Optional.of(D2015),
                Optional.of(D2020), "Texto antiguo.");
        index("Ley 39/2015, de 1 de octubre.", "a122", "Artículo 122", "new", Optional.of(D2020),
                Optional.empty(), "Texto vigente.");

        assertThat(lookup.find(LPAC_122, TODAY)).extracting(RetrievedFragment::text).containsExactly("Texto vigente.");
        assertThat(lookup.find(LPAC_122, LocalDate.of(2019, 6, 1))).extracting(RetrievedFragment::text)
                .containsExactly("Texto antiguo.");
    }

    @Test
    void aVersionNotYetInForceOrWithAnUnknownStartIsNeverReturned() {
        index("Ley 39/2015, de 1 de octubre.", "a122", "Artículo 122", "future", Optional.of(LocalDate.of(2030, 1, 1)),
                Optional.empty(), "Texto futuro.");
        index("Ley 39/2015, de 1 de octubre.", "a122", "Artículo 122", "unknown", Optional.empty(), Optional.empty(),
                "Texto sin fecha.");

        assertThat(lookup.find(LPAC_122, TODAY)).isEmpty();
    }

    @Test
    void ifTwoVersionsAreInForceTheOneThatStartedLastIsTheOnlyOne() {
        index("Ley 39/2015, de 1 de octubre.", "a122", "Artículo 122", "a", Optional.of(D2015), Optional.empty(),
                "Texto A.", "Apartado A.");
        index("Ley 39/2015, de 1 de octubre.", "a122", "Artículo 122", "b", Optional.of(D2020), Optional.empty(),
                "Texto B.");

        assertThat(lookup.find(LPAC_122, TODAY)).extracting(RetrievedFragment::text).containsExactly("Texto B.");
    }

    @Test
    void doesNotInterpretWildcardsOrQuotesInTheReference() {
        index("Ley 39/2015, de 1 de octubre.", "a122", "Artículo 122", "h1", Optional.of(D2015), Optional.empty(),
                "Artículo 122.");

        assertThat(lookup.find(new ArticleReference("%", "%"), TODAY)).isEmpty();
        assertThat(lookup.find(new ArticleReference("Ley 39/2015", "122' OR '1'='1"), TODAY)).isEmpty();
    }

    private void index(String normTitle, String blockId, String blockTitle, String hash, Optional<LocalDate> from,
                       Optional<LocalDate> until, String... texts) {
        var version = new ArticleVersion("BOE-A-2015-10565", normTitle, blockId, blockTitle,
                from.orElse(D2015), "BOE-A-2015-10565", hash, from, until, String.join("\n", texts));
        var fragments = new java.util.ArrayList<Fragment>();
        for (int i = 0; i < texts.length; i++) {
            fragments.add(new Fragment(version.reference(), i, texts[i]));
        }
        store.replaceFragments(version, List.copyOf(fragments));
    }
}
