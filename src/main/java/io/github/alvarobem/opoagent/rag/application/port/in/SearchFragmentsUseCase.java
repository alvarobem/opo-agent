package io.github.alvarobem.opoagent.rag.application.port.in;

import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult;

/** Finds the fragments in force today that best match a text. This is what other modules call to retrieve. */
public interface SearchFragmentsUseCase {

    SearchFragmentsResult search(SearchFragmentsQuery query);
}
