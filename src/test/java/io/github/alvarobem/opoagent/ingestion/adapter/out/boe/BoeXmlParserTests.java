package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoeXmlParserTests {

    private final BoeXmlParser parser = new BoeXmlParser();

    @Test
    void parsesASingleVersionBlock() throws IOException {
        var block = parser.block(Fixtures.read("bloque-BOE-A-1978-31229-a14.xml"));

        assertThat(block.id()).isEqualTo("a14");
        assertThat(block.type()).isEqualTo("precepto");
        assertThat(block.title()).isEqualTo("Artículo 14");
        assertThat(block.versions()).hasSize(1);
        var version = block.versions().get(0);
        assertThat(version.text()).startsWith("Artículo 14\n").contains("Los españoles son iguales ante la ley");
        assertThat(version.publicationDate()).isEqualTo(LocalDate.of(1978, 12, 29));
        assertThat(version.inForceFrom()).contains(LocalDate.of(1978, 12, 29));
        assertThat(version.inForceUntil()).isEmpty();
        assertThat(version.amendingNormId()).isEqualTo("BOE-A-1978-31229");
        assertThat(version.contentHash()).hasSize(64);
    }

    @Test
    void parsesABlockWithSeveralVersionsAndDropsFootnotes() throws IOException {
        var block = parser.block(Fixtures.read("bloque-BOE-A-1978-31229-a135-multiversion.xml"));

        assertThat(block.versions()).hasSizeGreaterThanOrEqualTo(2);
        var original = block.versions().get(0);
        var reform = block.versions().get(1);
        assertThat(original.amendingNormId()).isEqualTo("BOE-A-1978-31229");
        assertThat(reform.amendingNormId()).isEqualTo("BOE-A-2011-15210");
        assertThat(original.inForceUntil()).contains(LocalDate.of(2011, 9, 27));
        assertThat(reform.inForceFrom()).contains(LocalDate.of(2011, 9, 27));
        assertThat(original.contentHash()).isNotEqualTo(reform.contentHash());
        assertThat(reform.text()).doesNotContain("Se modifica por el art. único").doesNotContain("Ref. BOE");
    }

    @Test
    void aMissingFechaVigenciaIsAbsentNotGuessed() throws IOException {
        var block = parser.block(Fixtures.read("bloque-synthetic-sin-fecha-vigencia.xml"));

        var last = block.versions().get(1);
        assertThat(last.inForceFrom()).isEmpty();
        assertThat(last.publicationDate()).isEqualTo(LocalDate.of(1950, 1, 1));
        assertThat(block.versions().get(0).inForceUntil()).isEmpty();
    }

    @Test
    void parsesMetadata() throws IOException {
        var metadata = parser.metadata(Fixtures.read("metadatos-BOE-A-1978-31229.xml"));

        assertThat(metadata.id()).isEqualTo("BOE-A-1978-31229");
        assertThat(metadata.title()).isEqualTo("Constitución Española.");
        assertThat(metadata.rank()).isEqualTo("Constitución");
        assertThat(metadata.publicationDate()).isEqualTo(LocalDate.of(1978, 12, 29));
        assertThat(metadata.inForceFrom()).contains(LocalDate.of(1978, 12, 29));
        assertThat(metadata.updatedAt()).isEqualTo(Instant.parse("2026-11-04T09:17:15Z"));
        assertThat(metadata.repealed()).isFalse();
        assertThat(metadata.annulled()).isFalse();
        assertThat(metadata.consolidatedHtmlUrl()).isEqualTo("https://www.boe.es/buscar/act.php?id=BOE-A-1978-31229");
    }

    @Test
    void metadataWithoutFechaVigenciaIsAllowed() throws IOException {
        var metadata = parser.metadata(Fixtures.read("metadatos-synthetic-sin-fecha-vigencia.xml"));

        assertThat(metadata.inForceFrom()).isEmpty();
    }

    @Test
    void parsesTheIndexWithItsOwnDateFormat() throws IOException {
        var index = parser.index("BOE-A-2008-7919", Fixtures.read("indice-BOE-A-2008-7919.xml"));

        assertThat(index.normId()).isEqualTo("BOE-A-2008-7919");
        assertThat(index.entries()).hasSize(4);
        assertThat(index.entries().get(0).blockId()).isEqualTo("no");
        assertThat(index.entries().get(0).title()).isEmpty();
        assertThat(index.entries().get(0).updatedOn()).isEqualTo(LocalDate.of(2026, 11, 9));
        assertThat(index.entries().get(1).title()).isEqualTo("[preambulo]");
    }

    @Test
    void aBlockWithoutTitleGetsAnEmptyOneLikeTheIndexEntry() {
        var xml = "<response><data><bloque id=\"a1\" tipo=\"precepto\">"
                + "<version id_norma=\"BOE-A-1\" fecha_publicacion=\"20200101\"><p>x</p></version>"
                + "</bloque></data></response>";

        assertThat(parser.block(xml).title()).isEmpty();
    }

    @Test
    void malformedInputIsReportedAsMalformedResponse() {
        for (String body : new String[] {
                "not xml at all",
                "<response><status><code>200</code></status></response>",
                "<response><data/></response>",
                "<response><data><bloque id=\"a1\" tipo=\"precepto\" titulo=\"t\"/></data></response>",
                "<response><data><bloque id=\"a1\" tipo=\"precepto\" titulo=\"t\">"
                        + "<version id_norma=\"BOE-A-1\" fecha_publicacion=\"2020-01-01\"><p>x</p></version>"
                        + "</bloque></data></response>"}) {
            assertThatThrownBy(() -> parser.block(body))
                    .as(body)
                    .isInstanceOfSatisfying(BoeAccessException.class,
                            e -> assertThat(e.kind()).isEqualTo(Kind.MALFORMED_RESPONSE));
        }
    }

    @Test
    void doctypeDeclarationsAreRefusedSoExternalEntitiesCannotLoad() {
        var xxe = "<?xml version=\"1.0\"?><!DOCTYPE r [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                + "<response><data><bloque id=\"a1\" tipo=\"p\" titulo=\"&x;\"/></data></response>";

        assertThatThrownBy(() -> parser.block(xxe))
                .isInstanceOfSatisfying(BoeAccessException.class,
                        e -> assertThat(e.kind()).isEqualTo(Kind.MALFORMED_RESPONSE));
    }
}
