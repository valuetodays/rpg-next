package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.Files.FileType;
import com.badlogic.gdx.files.FileHandle;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Objects;

/** Read-only, reopenable WAV source for generated audio. Never opens a filesystem handle. */
final class GeneratedWaveFile extends FileHandle {
    private final byte[] bytes;

    GeneratedWaveFile(String name, byte[] wav) {
        super("generated-audio/" + name, FileType.Classpath);
        if (!name.matches("[A-Za-z0-9_-]+\\.wav")) {
            throw new IllegalArgumentException("Expected a simple WAV name");
        }
        bytes = Objects.requireNonNull(wav).clone();
    }

    @Override public InputStream read() {
        return new ByteArrayInputStream(bytes);
    }

    @Override public long length() {
        return bytes.length;
    }

    @Override public boolean exists() {
        return true;
    }
}
