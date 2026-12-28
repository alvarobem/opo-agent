package io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto;

import io.github.alvarobem.opoagent.ingestion.domain.Block;

import java.util.List;

/** A block as the BOE sends it. Becomes a {@link Block} only through {@link #toDomain()}, which validates. */
public record BlockDto(String id, String type, String title, List<BlockVersionDto> versions) {

    public Block toDomain() {
        return Block.of(id, type, title, versions.stream().map(BlockVersionDto::toDomain).toList());
    }
}
