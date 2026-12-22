package com.example;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Shared JSON setup and crash-safe writing for everything saved to disk. */
final class JsonFiles {
    static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)          // readable dates
            .enable(SerializationFeature.INDENT_OUTPUT)                       // readable files
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);      // files from newer versions still load

    private JsonFiles() {}

    /** Write to a temp file, then swap it in. A crash leaves the old file or the new one, never half of each. */
    static void writeAtomically(Path target, Object value) throws IOException {
        Files.createDirectories(target.getParent());
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        MAPPER.writeValue(temp.toFile(), value);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}