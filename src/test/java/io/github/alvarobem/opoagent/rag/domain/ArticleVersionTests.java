package io.github.alvarobem.opoagent.rag.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ArticleVersionTests {

    private static ArticleVersion version(String normTitle, String blockTitle) {
        return new ArticleVersion("BOE-A-2015-10565", normTitle, "a30", blockTitle, LocalDate.of(2015, 10, 2),
                "BOE-A-2015-10565", "hash", Optional.empty(), Optional.empty(), "texto");
    }

    @Test
    void theNormNameIsTheTitleUpToItsFirstComma() {
        var title = "Ley 39/2015, de 1 de octubre, del Procedimiento Administrativo Común de las Administraciones Públicas.";

        assertThat(version(title, "Artículo 30").normName()).isEqualTo("Ley 39/2015");
    }

    @Test
    void aTitleWithoutCommaLosesItsFinalPeriod() {
        assertThat(version("Constitución Española.", "Artículo 14").normName()).isEqualTo("Constitución Española");
    }

    @Test
    void anUntitledNormFallsBackToItsId() {
        assertThat(version("", "Artículo 14").normName()).isEqualTo("BOE-A-2015-10565");
    }

    @Test
    void theArticleIsTheBlockTitleWithoutTheWordArticulo() {
        assertThat(version("Ley 39/2015", "Artículo 30").article()).isEqualTo("30");
        assertThat(version("Ley 39/2015", "Artículo 30 bis").article()).isEqualTo("30 bis");
    }

    @Test
    void aProvisionKeepsItsWholeTitle() {
        assertThat(version("Ley 39/2015", "Disposición adicional segunda").article())
                .isEqualTo("Disposición adicional segunda");
    }

    @Test
    void anUntitledBlockFallsBackToItsId() {
        assertThat(version("Ley 39/2015", "").article()).isEqualTo("a30");
        assertThat(version("Ley 39/2015", "").reference()).isEqualTo("Ley 39/2015 · a30");
    }

    @Test
    void theReferenceJoinsTheShortNormNameAndTheBlockTitle() {
        assertThat(version("Ley 39/2015, de 1 de octubre.", "Artículo 30").reference())
                .isEqualTo("Ley 39/2015 · Artículo 30");
    }
}
