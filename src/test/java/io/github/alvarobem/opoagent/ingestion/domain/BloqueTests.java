package io.github.alvarobem.opoagent.ingestion.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BloqueTests {

    private static final LocalDate D1978 = LocalDate.of(1978, 12, 29);
    private static final LocalDate D2011 = LocalDate.of(2011, 9, 27);

    @Test
    void hashDependsOnlyOnTheTextIgnoringWhitespaceRuns() {
        var a = VersionBloque.of("Artículo 1\nTexto  uno", D1978, Optional.of(D1978), "BOE-A-1");
        var b = VersionBloque.of("Artículo 1 Texto uno", D2011, Optional.of(D2011), "BOE-A-2");
        var c = VersionBloque.of("Artículo 1 Texto dos", D1978, Optional.of(D1978), "BOE-A-1");

        assertThat(a.contentHash()).hasSize(64).isEqualTo(b.contentHash()).isNotEqualTo(c.contentHash());
    }

    @Test
    void eachVersionEndsWhereTheNextOneStarts() {
        var first = VersionBloque.of("uno", D1978, Optional.of(D1978), "BOE-A-1");
        var second = VersionBloque.of("dos", D2011, Optional.of(D2011), "BOE-A-2");

        var bloque = Bloque.of("a135", "precepto", "Artículo 135", List.of(first, second));

        assertThat(bloque.versiones().get(0).vigenteHasta()).contains(D2011);
        assertThat(bloque.versiones().get(1).vigenteHasta()).isEmpty();
    }

    @Test
    void anUnknownStartIsNeverGuessedIntoAnEnd() {
        var first = VersionBloque.of("uno", D1978, Optional.of(D1978), "BOE-A-1");
        var second = VersionBloque.of("dos", D2011, Optional.empty(), "BOE-A-2");

        var bloque = Bloque.of("a1", "precepto", "Artículo 1", List.of(first, second));

        assertThat(bloque.versiones().get(0).vigenteHasta()).isEmpty();
        assertThat(bloque.versiones().get(1).vigenteDesde()).isEmpty();
    }

    @Test
    void aBlockNeedsAnIdAndAtLeastOneVersion() {
        assertThatThrownBy(() -> Bloque.of(" ", "precepto", "t", List.of(
                VersionBloque.of("x", D1978, Optional.of(D1978), "BOE-A-1"))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Bloque.of("a1", "precepto", "t", List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aVersionNeedsTextAndAModifyingNorm() {
        assertThatThrownBy(() -> VersionBloque.of("  ", D1978, Optional.of(D1978), "BOE-A-1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> VersionBloque.of("x", D1978, Optional.of(D1978), ""))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
