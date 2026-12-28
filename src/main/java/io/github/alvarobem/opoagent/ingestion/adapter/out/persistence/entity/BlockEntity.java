package io.github.alvarobem.opoagent.ingestion.adapter.out.persistence.entity;

import io.github.alvarobem.opoagent.ingestion.domain.Block;

import java.util.List;

/** A {@code block} row, identified inside its norm by the BOE block id. */
public record BlockEntity(String boeBlockId, String type, String title) {

    public static BlockEntity from(Block block) {
        return new BlockEntity(block.id(), block.type(), block.title());
    }

    public Block toDomain(List<BlockVersionEntity> versions) {
        return new Block(boeBlockId, type, title, versions.stream().map(BlockVersionEntity::toDomain).toList());
    }
}
