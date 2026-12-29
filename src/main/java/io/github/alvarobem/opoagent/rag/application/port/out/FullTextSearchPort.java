package io.github.alvarobem.opoagent.rag.application.port.out;

import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;

import java.time.LocalDate;
import java.util.List;

/** Full-text search over the stored fragments. */
public interface FullTextSearchPort {

    /**
     * At most {@code topK} fragments containing any word of {@code text}, best first (the more distinct words a
     * fragment holds, the better it ranks), among the versions in force on
     * {@code onDate}. A version is in force when it started on or before that date and has not ended by it; a version
     * whose start is unknown is never in force, because dates are not guessed.
     */
    List<RetrievedFragment> search(String text, int topK, LocalDate onDate);
}
