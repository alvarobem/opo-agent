package io.github.alvarobem.opoagent.rag.application.port.out;

import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;

import java.util.List;

/** Where the text to index comes from: every version of every ingested article. */
public interface CorpusSourcePort {

    List<ArticleVersion> findAllVersions();
}
