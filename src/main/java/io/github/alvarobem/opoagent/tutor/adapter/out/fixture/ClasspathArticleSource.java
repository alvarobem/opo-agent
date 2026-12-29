package io.github.alvarobem.opoagent.tutor.adapter.out.fixture;

import lombok.RequiredArgsConstructor;
import io.github.alvarobem.opoagent.tutor.application.port.out.ArticleSourcePort;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;

/**
 * Reads the hand-loaded articles from a JSON file on the classpath and gives all of them whatever the question. Only
 * used with {@code opo.chat.source=fixture}, for the abstention eval of P1-02; the corpus is the default.
 */
@Component
@ConditionalOnProperty(name = "opo.chat.source", havingValue = "fixture")
@RequiredArgsConstructor
class ClasspathArticleSource implements ArticleSourcePort {

    @Value("${opo.chat.fixture:classpath:fixtures/articles.json}")
    private final Resource file;
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Override
    public List<Article> findRelevant(String question) {
        try (InputStream in = file.getInputStream()) {
            return mapper.readValue(in, FixtureFile.class).articles().stream().map(FixtureArticle::toDomain).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read article fixture " + file, e);
        }
    }

    record FixtureFile(String source, List<FixtureArticle> articles) {
    }

    record FixtureArticle(String norm, String article, LocalDate versionDate, String boeId, String text) {

        Article toDomain() {
            return new Article(new ArticleRef(norm, article), versionDate, boeId, text);
        }
    }
}
