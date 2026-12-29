package io.github.alvarobem.opoagent.tutor.adapter.in.tool;

import java.util.List;

/**
 * What a tool returns to the model: either a result (possibly with an empty list, which is a valid outcome) or a
 * {@link ToolError}. Only the fields the model needs: the rest of the retrieved data stays out of its context.
 */
public sealed interface ToolResponse permits ToolResponse.Results, ToolError {

    /** @param query what was asked, echoed so an empty list is clearly "searched, found nothing" */
    record Results(String query, List<Fragment> results) implements ToolResponse {

        public Results {
            results = List.copyOf(results);
        }
    }

    /** @param versionDate when this version of the article came into force (ISO-8601) */
    record Fragment(String norm, String article, String versionDate, String text) {
    }
}
