package com.example.repoz2;

import java.nio.file.Path;

public final class JsonFile {
    private final Path path;
    public JsonFile(Path path) { this.path = path; }
    public Path path() { return path; }
}
