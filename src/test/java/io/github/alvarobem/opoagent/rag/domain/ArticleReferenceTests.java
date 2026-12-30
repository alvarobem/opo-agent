package io.github.alvarobem.opoagent.rag.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ArticleReferenceTests {

    private static ArticleReference ref(String norm, String article) {
        return new ArticleReference(norm, article);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "art. 122 de la 39/2015",
            "Art 122 de la Ley 39/2015",
            "artículo 122 de la Ley 39/2015",
            "ARTÍCULO 122 LEY 39/2015",
            "¿Qué dice el articulo 122 de la ley 39/2015?",
            "En la Ley 39/2015, ¿qué establece el artículo 122?",
            "art. 122 LPAC"})
    void recognisesTheFormsOfArticleAndNorm(String question) {
        assertThat(ArticleReference.find(question)).contains(ref("Ley 39/2015", "122"));
    }

    @Test
    void aReferenceIsTheIdOfTheArticleItNames() {
        assertThat(ArticleReference.find("art. 30 bis LPAC").orElseThrow().id())
                .isEqualTo(new ArticleId("Ley 39/2015", "30 bis"));
    }

    @Test
    void theSameNormOrArticleMentionedTwiceIsStillOneReference() {
        assertThat(ArticleReference.find("el artículo 122 (art. 122) de la LPAC, la Ley 39/2015"))
                .contains(ref("Ley 39/2015", "122"));
    }

    @Test
    void anArticleWithBisOrTerKeepsItAsLowerCase() {
        assertThat(ArticleReference.find("artículo 30 BIS de la Ley 39/2015")).contains(ref("Ley 39/2015", "30 bis"));
        assertThat(ArticleReference.find("art. 30 ter LPAC")).contains(ref("Ley 39/2015", "30 ter"));
    }

    @Test
    void theNormsOfTheCorpusAreRecognisedByTheirUsualNames() {
        assertThat(ArticleReference.find("art. 14 CE")).contains(ref("Constitución Española", "14"));
        assertThat(ArticleReference.find("artículo 14 de la Constitución")).contains(ref("Constitución Española", "14"));
        assertThat(ArticleReference.find("artículo 14 de la Constitución Española"))
                .contains(ref("Constitución Española", "14"));
        assertThat(ArticleReference.find("art. 3 LRJSP")).contains(ref("Ley 40/2015", "3"));
        assertThat(ArticleReference.find("art. 3 de la Ley 40/2015")).contains(ref("Ley 40/2015", "3"));
    }

    @Test
    void aBareNumberAndYearIsALawOnlyWhenTheQuestionSaysLa() {
        assertThat(ArticleReference.find("art. 3 de la 40/2015")).contains(ref("Ley 40/2015", "3"));
        assertThat(ArticleReference.find("art. 3 del 40/2015")).isEmpty();
        assertThat(ArticleReference.find("art. 3 40/2015")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "¿Cómo se cuentan los plazos señalados por días?",
            "art. 122",
            "Ley 39/2015",
            "artículo de la Ley 39/2015",
            "artículos 21 y 22 de la Ley 39/2015",
            "art. 21 y art. 22 de la Ley 39/2015",
            "art. 21 de la Ley 39/2015 y art. 14 CE",
            "art. 21 de la Ley 39/2015 y de la Ley 40/2015",
            ""})
    void rejectsWhatIsMissingOrAmbiguousInsteadOfGuessing(String question) {
        assertThat(ArticleReference.find(question)).isEqualTo(Optional.empty());
    }

    @Test
    void aWellFormedReferenceToANormTheCorpusDoesNotHaveIsStillAReference() {
        assertThat(ArticleReference.find("art. 21 de la Ley 99/2099")).contains(ref("Ley 99/2099", "21"));
    }

    @Test
    void aMissingTextIsNotAReference() {
        assertThat(ArticleReference.find(null)).isEmpty();
    }

    @Test
    void anArticleNumberMustNotBeFollowedByMoreDigits() {
        assertThat(ArticleReference.find("art. 12a de la Ley 39/2015")).isEmpty();
        assertThat(ArticleReference.find("art. 1.5 de la Ley 39/2015")).isEmpty();
    }
}
