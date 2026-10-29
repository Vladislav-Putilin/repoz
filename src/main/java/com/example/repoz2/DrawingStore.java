package com.example.repoz2;

import java.io.*;
import java.nio.file.*;
import java.util.Set;

/** Сохранение и открытие редактируемого проекта в формате Java .ser. */
public class DrawingStore {
    public void save(Drawing drawing, Path path) throws IOException {
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(path))) {
            output.writeObject(drawing);
        }
    }

    public Drawing load(Path path) throws IOException {
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(path))) {
            input.setObjectInputFilter(DrawingStore::filter);
            Object object = input.readObject();
            if (!(object instanceof Drawing drawing)) throw new IOException("Это не файл рисунка");
            if (drawing.getShapes().size() > 100_000) throw new IOException("Слишком много объектов");
            drawing.getSettings().validate();
            return drawing.copy(); // Проверяет параметры через конструкторы объектов.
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
