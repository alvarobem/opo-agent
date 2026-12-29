package io.github.alvarobem.opoagent.tutor.adapter.out.fixture;

import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ClasspathArticleSourceTests {

    @Test
    void loadsArticlesWithNormArticleVersionBoeAndText() {
        var source = new ClasspathArticleSource(new ClassPathResource("fixtures/articles-test.json"), JsonMapper.builder().build());

        assertThat(source.findRelevant("¿plazo?")).containsExactly(new Article(new ArticleRef("Ley 39/2015", "21"),
                LocalDate.of(2023, 1, 1), "BOE-A-2015-10565", "sample text"));
    }

    @Test
    void theShippedFixtureIsReadable() {
        var source = new ClasspathArticleSource(new ClassPathResource("fixtures/articles.json"), JsonMapper.builder().build());

        assertThat(source.findRelevant("¿plazo?")).hasSizeBetween(5, 10);
    }
}
