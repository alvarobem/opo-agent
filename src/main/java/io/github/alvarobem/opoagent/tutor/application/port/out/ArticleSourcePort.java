package io.github.alvarobem.opoagent.tutor.application.port.out;

import io.github.alvarobem.opoagent.tutor.domain.Article;

import java.util.List;

/**
 * Where the articles the model may use come from: the ones most relevant to a question. Best first; one article may
 * come in several pieces. Empty when nothing in force is relevant.
 */
public interface ArticleSourcePort {

    List<Article> findRelevant(String question);
}
