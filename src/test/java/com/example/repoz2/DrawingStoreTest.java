package com.example.repoz2;

import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DrawingStoreTest {
    private final Path directory = Path.of("target", "store-tests", java.util.UUID.randomUUID().toString());
    private final DrawingStore store = new DrawingStore();

    DrawingStoreTest() throws IOException { Files.createDirectories(directory); }

    @Test void roundTripsBothFormatsWithGeometryStylesAndSettings() throws Exception {
        for (DrawingStore.Format format : DrawingStore.Format.values()) {
            Drawing original = new Drawing();
            original.add(new Point(1, 2, "red"));
            original.add(new Circle(-5, 7, 18, "blue"));
            original.add(new Square(900, 520, 8, "green"));
            Settings settings = original.getSettings();
            settings.backgroundColor = "#e0e0e0"; settings.fillColor = "#ff008080";
            settings.borderColor = "#00ff00"; settings.borderWidth = 5;
            settings.shadow = true; settings.shadowColor = "#00000040"; settings.shadowX = -8; settings.shadowY = 12;
            original.add(settings.decorate(new Polygon(EditorModelTest.triangle())));
            Path path = directory.resolve("drawing" + format.extension);
            store.save(original, path, format);
            Drawing restored = store.load(path);
            assertEquals(4, restored.getShapes().size());
            for (int i = 0; i < 3; i++) {
                Pixel before = (Pixel) original.getShapes().get(i), after = (Pixel) restored.getShapes().get(i);
                assertEquals(before.getClass(), after.getClass());
                assertEquals(before.getX(), after.getX()); assertEquals(before.getY(), after.getY());
                assertEquals(before.getSize(), after.getSize()); assertEquals(before.getColor(), after.getColor());
            }
            ShapeDecorator decorated = (ShapeDecorator) restored.getShapes().getLast();
            assertEquals(EditorModelTest.triangle(), decorated.polygon().getVertices());
            Settings actual = Settings.from(decorated, new Settings());
            assertEquals(settings.fillColor, actual.fillColor); assertEquals(settings.borderColor, actual.borderColor);
            assertEquals(5, actual.borderWidth); assertEquals(settings.shadowColor, actual.shadowColor);
            assertEquals(-8, actual.shadowX); assertEquals(12, actual.shadowY);
            assertEquals(settings.backgroundColor, restored.getSettings().backgroundColor);
            EditorModel model = new EditorModel(); model.open(restored);
            model.select(70, 50); model.moveSelected(10, 0); model.undo();
            assertEquals(20, model.getDrawing().getShapes().getLast().bounds().getMinX());
            // Замена существующего файла тоже работает.
            store.save(restored, path, format); assertEquals(4, store.load(path).getShapes().size());
        }
    }

    @Test void rejectsCorruptTruncatedAndForeignFiles() throws Exception {
        Path file = directory.resolve("bad.ser");
        Files.writeString(file, "не рисунок");
        assertThrows(IOException.class, () -> store.load(file));
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(file))) {
            output.writeObject(new java.util.Date());
        }
        assertThrows(IOException.class, () -> store.load(file));
        store.save(new Drawing(), file, DrawingStore.Format.JAVA);
        byte[] bytes = Files.readAllBytes(file);
        Files.write(file, java.util.Arrays.copyOf(bytes, bytes.length / 2));
        assertThrows(IOException.class, () -> store.load(file));
    }

    @Test void rejectsSerializedInvalidSettingsAndPreservesCurrentDrawingOnFailure() throws Exception {
        Drawing invalid = new Drawing(); invalid.getSettings().brushSize = Double.NaN;
        Path file = directory.resolve("invalid.ser");
        store.save(invalid, file, DrawingStore.Format.JAVA);
        EditorModel model = new EditorModel(); model.addPixel(10, 10);
        assertThrows(IOException.class, () -> model.open(store.load(file)));
        assertEquals(1, model.getDrawing().getShapes().size());
    }
}
