package io.github.alvarobem.opoagent.rag.domain;

/** The vector that represents the meaning of a text. Texts with a similar meaning have close vectors. */
public record Embedding(float[] values) {

    public Embedding {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("An embedding needs at least one value");
        }
        for (float value : values) {
            if (!Float.isFinite(value)) {
                throw new IllegalArgumentException("An embedding cannot hold NaN or infinite values");
            }
        }
        values = values.clone();
    }

    @Override
    public float[] values() {
        return values.clone();
    }

    public int dimensions() {
        return values.length;
    }
}
