package io.github.alvarobem.opoagent.rag.application.port.out;

import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;

import java.time.LocalDate;
import java.util.List;

/** Vector search over the embedded fragments. */
public interface VectorSearchPort {

    /**
     * The {@code topK} fragments nearest in meaning to {@code text}, best first, among the versions in force on
     * {@code onDate} (same meaning of "in force" as {@link FullTextSearchPort}). Unlike full text it always finds
     * {@code topK} fragments when there are that many embedded, however unrelated: there is no "nothing matches".
     */
    List<RetrievedFragment> search(String text, int topK, LocalDate onDate);
}
