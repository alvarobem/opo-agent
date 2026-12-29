package io.github.alvarobem.opoagent.ingestion.domain;

import java.util.Objects;

/** A stored block together with the norm it belongs to. */
public record NormBlock(String normId, String normTitle, Block block) {

    public NormBlock {
        if (normId == null || normId.isBlank()) {
            throw new IllegalArgumentException("A block needs the id of its norm");
        }
        Objects.requireNonNull(normTitle, "normTitle");
        Objects.requireNonNull(block, "block");
    }
}
