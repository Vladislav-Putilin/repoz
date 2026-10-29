package com.example.repoz2;

import java.nio.file.Path;

/** Самостоятельный результат SVG-строителя. */
public final class SvgFile {
    private final Path path;
    public SvgFile(Path path) { this.path = path; }
    public Path path() { return path; }
}
