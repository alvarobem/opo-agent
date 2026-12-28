package io.github.alvarobem.opoagent.tutor.application.port.out;

import io.github.alvarobem.opoagent.tutor.domain.Article;

import java.util.List;

/** Where the articles the model may use come from (hand-loaded fixture now, the corpus later). */
public interface ArticleSourcePort {

    List<Article> loadAll();
}
