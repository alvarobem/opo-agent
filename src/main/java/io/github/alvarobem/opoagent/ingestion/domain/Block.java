package io.github.alvarobem.opoagent.ingestion.domain;

import java.util.ArrayList;
import java.util.List;

/** A block of a norm (an article, the preamble...) with all its versions in source order. */
public record Block(String id, String type, String title, List<BlockVersion> versions) {

    public Block {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A block needs an id");
        }
        if (versions == null || versions.isEmpty()) {
            throw new IllegalArgumentException("A block needs at least one version");
        }
        versions = List.copyOf(versions);
    }

    /**
     * Builds the block closing each version's range where the next one starts. The end stays absent when either
     * start is unknown or the next start is not later.
     */
    public static Block of(String id, String type, String title, List<BlockVersion> versions) {
        var closed = new ArrayList<BlockVersion>(versions.size());
        for (int i = 0; i < versions.size(); i++) {
            var version = versions.get(i);
            if (i + 1 < versions.size()) {
                var start = version.inForceFrom();
                var nextStart = versions.get(i + 1).inForceFrom();
                if (start.isPresent() && nextStart.isPresent() && nextStart.get().isAfter(start.get())) {
                    version = version.endingAt(nextStart.get());
                }
            }
            closed.add(version);
        }
        return new Block(id, type, title, closed);
    }
}
