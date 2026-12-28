package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Reads the recorded BOE responses in {@code src/test/resources/boe/}. */
final class Fixtures {

    private Fixtures() {
    }

    static String read(String name) throws IOException {
        try (InputStream in = Fixtures.class.getResourceAsStream("/boe/" + name)) {
            if (in == null) {
                throw new IOException("Missing fixture " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
