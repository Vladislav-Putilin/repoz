package com.example.repoz2;

import java.io.*;
import java.nio.file.*;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Файловое хранение отделено от Drawing. Оба формата сохраняют редактируемые объекты. */
public class DrawingStore {
    public enum Format {
        JAVA("Java (.ser)", ".ser"), GZIP("Java + GZIP (.ser.gz)", ".ser.gz");
        public final String title, extension;
        Format(String title, String extension) { this.title = title; this.extension = extension; }
        @Override public String toString() { return title; }
    }

    public void save(Drawing drawing, Path path, Format format) throws IOException {
        Path target = path.toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), "drawing-", ".tmp");
        try {
            try (OutputStream file = Files.newOutputStream(temporary);
                 OutputStream encoded = format == Format.GZIP ? new GZIPOutputStream(file) : file;
                 ObjectOutputStream output = new ObjectOutputStream(encoded)) {
                output.writeObject(drawing);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException error) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public Drawing load(Path path) throws IOException {
        try (BufferedInputStream file = new BufferedInputStream(Files.newInputStream(path))) {
            file.mark(2);
            boolean compressed = file.read() == 0x1f && file.read() == 0x8b;
            file.reset();
            try (InputStream decoded = compressed ? new GZIPInputStream(file) : file;
                 ObjectInputStream input = new ObjectInputStream(decoded)) {
                input.setObjectInputFilter(DrawingStore::filter);
                Object object = input.readObject();
                if (!(object instanceof Drawing drawing)) throw new IOException("Это не файл рисунка");
                if (drawing.getShapes().size() > 100_000) throw new IOException("Слишком много объектов");
                drawing.getSettings().validate();
                return drawing.copy(); // Проверяет параметры через конструкторы объектов.
            }
        } catch (ClassNotFoundException | RuntimeException error) {
            throw new IOException("Некорректные данные рисунка", error);
        }
    }

    private static final Set<Class<?>> ALLOWED = Set.of(Drawing.class, Settings.class,
            Pixel.class, Point.class, Circle.class, Square.class, Vertex.class, Polygon.class,
            ShapeDecorator.class, FillDecorator.class, BorderDecorator.class, ShadowDecorator.class,
            java.util.ArrayList.class, Object.class, String.class);

    private static ObjectInputFilter.Status filter(ObjectInputFilter.FilterInfo info) {
        if (info.depth() > 32 || info.references() > 500_000 || info.streamBytes() > 32_000_000
                || info.arrayLength() > 200_000) return ObjectInputFilter.Status.REJECTED;
        Class<?> type = info.serialClass();
        if (type == null) return ObjectInputFilter.Status.UNDECIDED;
        if (type.isArray()) type = type.getComponentType();
        return ALLOWED.contains(type) ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
    }
}
