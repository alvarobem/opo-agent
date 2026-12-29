package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.out.FragmentStorePort;
import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import io.github.alvarobem.opoagent.rag.domain.Fragment;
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
class JdbcFragmentStoreAdapterTests {

    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);
    private static final LocalDate D2016 = LocalDate.of(2016, 10, 2);
    private static final String REF = "Ley 39/2015 · Artículo 30";

    @Autowired
    FragmentStorePort store;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void cleanTable() {
        jdbc.execute("truncate table fragment restart identity");
    }

    @Test
    void storesEveryFragmentWithItsVersionAndDates() {
        store.replaceFragments(version(D2015, "h1", Optional.of(D2016)), List.of(
                new Fragment(REF, 0, "1. Salvo que por Ley se disponga otro cómputo, los plazos señalados por días."),
                new Fragment(REF, 1, "2. Si el plazo se fija en meses o años, éstos se computarán de fecha a fecha.")));

        var rows = jdbc.queryForList("select position, reference, in_force_from, in_force_until, norm_boe_id, "
                + "block_id, content_hash from fragment order by position");

        assertThat(rows).hasSize(2);
        assertThat(rows.getFirst()).containsEntry("reference", REF).containsEntry("norm_boe_id", "BOE-A-2015-10565")
                .containsEntry("block_id", "a30").containsEntry("content_hash", "h1");
        assertThat(rows.getFirst().get("in_force_from").toString()).isEqualTo("2015-10-02");
        var citation = jdbc.queryForMap("select norm_name, article, amending_norm_id from fragment limit 1");
        assertThat(citation).containsEntry("norm_name", "Ley 39/2015").containsEntry("article", "30")
                .containsEntry("amending_norm_id", "BOE-A-2015-10565");
        assertThat(rows.getFirst().get("in_force_until").toString()).isEqualTo("2016-10-02");
    }

    @Test
    void indexingTheSameVersionAgainLeavesNoDuplicates() {
        var version = version(D2015, "h1", Optional.empty());
        var fragments = List.of(new Fragment(REF, 0, "Los plazos señalados por días se cuentan desde el día siguiente."));

        store.replaceFragments(version, fragments);
        store.replaceFragments(version, fragments);

        assertThat(count()).isEqualTo(1);
    }

    @Test
    void indexingAgainWithFewerFragmentsDropsTheStaleOnes() {
        var version = version(D2015, "h1", Optional.empty());
        store.replaceFragments(version, List.of(new Fragment(REF, 0, "uno"), new Fragment(REF, 1, "dos"),
                new Fragment(REF, 2, "tres")));

        store.replaceFragments(version, List.of(new Fragment(REF, 0, "uno dos tres")));

        assertThat(jdbc.queryForList("select text from fragment", String.class)).containsExactly("uno dos tres");
    }

    @Test
    void everyVersionOfAnArticleKeepsItsOwnFragments() {
        store.replaceFragments(version(D2015, "h1", Optional.of(D2016)), List.of(new Fragment(REF, 0, "texto antiguo")));
        store.replaceFragments(version(D2016, "h2", Optional.empty()), List.of(new Fragment(REF, 0, "texto nuevo")));

        assertThat(jdbc.queryForList("select text from fragment order by publication_date", String.class))
                .containsExactly("texto antiguo", "texto nuevo");
    }

    @Test
    void theSearchVectorMatchesInflectedSpanishWords() {
        store.replaceFragments(version(D2015, "h1", Optional.empty()), List.of(
                new Fragment(REF, 0, "Los plazos señalados por días se cuentan desde el día siguiente.")));

        var matches = jdbc.queryForObject(
                "select count(*) from fragment where search_vector @@ plainto_tsquery('spanish', 'plazo señalado')",
                Integer.class);

        assertThat(matches).isEqualTo(1);
    }

    private int count() {
        return jdbc.queryForObject("select count(*) from fragment", Integer.class);
    }

    private static ArticleVersion version(LocalDate publication, String hash, Optional<LocalDate> until) {
        return new ArticleVersion("BOE-A-2015-10565", "Ley 39/2015", "a30", "Artículo 30", publication,
                "BOE-A-2015-10565", hash, Optional.of(publication), until, "texto");
    }
}
