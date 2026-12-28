package io.github.alvarobem.opoagent.rag.application.result;

import java.time.LocalDate;
import java.util.List;

/** The best fragments for a query, best first. Empty when nothing in force matches. */
public record SearchFragmentsResult(List<Hit> fragments) {

    public SearchFragmentsResult {
        fragments = List.copyOf(fragments);
    }

    /**
     * One fragment with what a citation needs. {@code versionDate} is when this version of the article came into
     * force and {@code boeId} the BOE document it was published in. {@code rank} only orders the hits of this one
     * search and is meant for evals and traces: it is not comparable between searches and must never decide whether
     * to answer or abstain.
     */
    public record Hit(String norm, String article, LocalDate versionDate, String boeId, String text, double rank) {
    }
}
