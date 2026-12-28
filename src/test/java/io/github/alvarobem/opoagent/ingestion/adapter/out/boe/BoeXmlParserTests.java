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
        var bloque = parser.bloque(Fixtures.read("bloque-BOE-A-1978-31229-a14.xml"));

        assertThat(bloque.id()).isEqualTo("a14");
        assertThat(bloque.tipo()).isEqualTo("precepto");
        assertThat(bloque.titulo()).isEqualTo("Artículo 14");
        assertThat(bloque.versiones()).hasSize(1);
        var version = bloque.versiones().get(0);
        assertThat(version.texto()).startsWith("Artículo 14\n").contains("Los españoles son iguales ante la ley");
        assertThat(version.fechaPublicacion()).isEqualTo(LocalDate.of(1978, 12, 29));
        assertThat(version.vigenteDesde()).contains(LocalDate.of(1978, 12, 29));
        assertThat(version.vigenteHasta()).isEmpty();
        assertThat(version.normaModificadora()).isEqualTo("BOE-A-1978-31229");
        assertThat(version.contentHash()).hasSize(64);
    }

    @Test
    void parsesABlockWithSeveralVersionsAndDropsFootnotes() throws IOException {
        var bloque = parser.bloque(Fixtures.read("bloque-BOE-A-1978-31229-a135-multiversion.xml"));

        assertThat(bloque.versiones()).hasSizeGreaterThanOrEqualTo(2);
        var original = bloque.versiones().get(0);
        var reform = bloque.versiones().get(1);
        assertThat(original.normaModificadora()).isEqualTo("BOE-A-1978-31229");
        assertThat(reform.normaModificadora()).isEqualTo("BOE-A-2011-15210");
        assertThat(original.vigenteHasta()).contains(LocalDate.of(2011, 9, 27));
        assertThat(reform.vigenteDesde()).contains(LocalDate.of(2011, 9, 27));
        assertThat(original.contentHash()).isNotEqualTo(reform.contentHash());
        assertThat(reform.texto()).doesNotContain("Se modifica por el art. único").doesNotContain("Ref. BOE");
    }

    @Test
    void aMissingFechaVigenciaIsAbsentNotGuessed() throws IOException {
        var bloque = parser.bloque(Fixtures.read("bloque-synthetic-sin-fecha-vigencia.xml"));

        var last = bloque.versiones().get(1);
        assertThat(last.vigenteDesde()).isEmpty();
        assertThat(last.fechaPublicacion()).isEqualTo(LocalDate.of(1950, 1, 1));
        assertThat(bloque.versiones().get(0).vigenteHasta()).isEmpty();
    }

    @Test
    void parsesMetadata() throws IOException {
        var metadatos = parser.metadatos(Fixtures.read("metadatos-BOE-A-1978-31229.xml"));

        assertThat(metadatos.id()).isEqualTo("BOE-A-1978-31229");
        assertThat(metadatos.titulo()).isEqualTo("Constitución Española.");
        assertThat(metadatos.rango()).isEqualTo("Constitución");
        assertThat(metadatos.fechaPublicacion()).isEqualTo(LocalDate.of(1978, 12, 29));
        assertThat(metadatos.fechaVigencia()).contains(LocalDate.of(1978, 12, 29));
        assertThat(metadatos.fechaActualizacion()).isEqualTo(Instant.parse("2026-11-04T09:17:15Z"));
        assertThat(metadatos.derogada()).isFalse();
        assertThat(metadatos.anulada()).isFalse();
        assertThat(metadatos.urlHtmlConsolidada()).isEqualTo("https://www.boe.es/buscar/act.php?id=BOE-A-1978-31229");
    }

    @Test
    void metadataWithoutFechaVigenciaIsAllowed() throws IOException {
        var metadatos = parser.metadatos(Fixtures.read("metadatos-synthetic-sin-fecha-vigencia.xml"));

        assertThat(metadatos.fechaVigencia()).isEmpty();
    }

    @Test
    void parsesTheIndexWithItsOwnDateFormat() throws IOException {
        var indice = parser.indice("BOE-A-2008-7919", Fixtures.read("indice-BOE-A-2008-7919.xml"));

        assertThat(indice.normaId()).isEqualTo("BOE-A-2008-7919");
        assertThat(indice.entradas()).hasSize(4);
        assertThat(indice.entradas().get(0).bloqueId()).isEqualTo("no");
        assertThat(indice.entradas().get(0).titulo()).isEmpty();
        assertThat(indice.entradas().get(0).fechaActualizacion()).isEqualTo(LocalDate.of(2026, 11, 9));
        assertThat(indice.entradas().get(1).titulo()).isEqualTo("[preambulo]");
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
            assertThatThrownBy(() -> parser.bloque(body))
                    .as(body)
                    .isInstanceOfSatisfying(BoeAccessException.class,
                            e -> assertThat(e.kind()).isEqualTo(Kind.MALFORMED_RESPONSE));
        }
    }

    @Test
    void doctypeDeclarationsAreRefusedSoExternalEntitiesCannotLoad() {
        var xxe = "<?xml version=\"1.0\"?><!DOCTYPE r [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                + "<response><data><bloque id=\"a1\" tipo=\"p\" titulo=\"&x;\"/></data></response>";

        assertThatThrownBy(() -> parser.bloque(xxe))
                .isInstanceOfSatisfying(BoeAccessException.class,
                        e -> assertThat(e.kind()).isEqualTo(Kind.MALFORMED_RESPONSE));
    }
}
