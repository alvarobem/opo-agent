package io.github.alvarobem.opoagent.rag.application.port.in;

import io.github.alvarobem.opoagent.rag.application.query.LookupArticleQuery;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;

/** RF02 direct reference: resolves "art. 122 de la 39/2015" by an exact query, with no search and no model. */
public interface LookupArticleUseCase {

    LookupArticleResult lookup(LookupArticleQuery query);
}
