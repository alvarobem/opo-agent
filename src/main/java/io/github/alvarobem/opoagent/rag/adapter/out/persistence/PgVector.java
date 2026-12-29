package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.domain.Embedding;

/** The text form pgvector reads, {@code [0.1,0.2,...]}, to be cast with {@code CAST(:x AS vector)}. */
final class PgVector {

    private PgVector() {
    }

    static String literal(Embedding embedding) {
        var values = embedding.values();
        var text = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                text.append(',');
            }
            text.append(values[i]);
        }
        return text.append(']').toString();
    }
}
