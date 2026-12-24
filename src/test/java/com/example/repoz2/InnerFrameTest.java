package com.example.repoz2;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class InnerFrameTest {
    static List<Vertex> rectangle() {
        return List.of(new Vertex(20, 20), new Vertex(120, 20), new Vertex(120, 100), new Vertex(20, 100));
    }

    @Test void makesFrameAtRequestedDistanceAndKeepsOriginalGeometry() {
        Polygon polygon = new Polygon(rectangle());
        InnerFrameDecorator frame = new InnerFrameDecorator(polygon, "red", 10);
        var bounds = InnerFrameDecorator.frameArea(rectangle(), 10).getBounds2D();
        assertEquals(30, bounds.getMinX(), 0.0001);
        assertEquals(30, bounds.getMinY(), 0.0001);
        assertEquals(80, bounds.getWidth(), 0.0001);
        assertEquals(60, bounds.getHeight(), 0.0001);
        assertEquals(rectangle(), frame.getVertices());
        assertEquals(polygon.getArea(), frame.getArea());
        InnerFrameDecorator copy = frame.copy();
        copy.move(5, 7);
        assertEquals(new Vertex(25, 27), copy.getVertices().getFirst());
        assertEquals(rectangle(), frame.getVertices());
        assertEquals("red", copy.getColor()); assertEquals(10, copy.getInset());
    }

    @Test void handlesConcavePolygonReversedVerticesAndExcessiveInset() {
        List<Vertex> concave = List.of(new Vertex(0, 0), new Vertex(100, 0), new Vertex(100, 30),
                new Vertex(30, 30), new Vertex(30, 100), new Vertex(0, 100));
        var inner = InnerFrameDecorator.frameArea(concave, 5);
        var reversed = InnerFrameDecorator.frameArea(concave.reversed(), 5);
        var difference = new java.awt.geom.Area(inner);
        difference.exclusiveOr(reversed);
        assertTrue(difference.isEmpty());
        assertTrue(inner.contains(10, 70)); assertFalse(inner.contains(50, 50));
        var outside = new java.awt.geom.Area(inner);
        var path = new java.awt.geom.Path2D.Double();
        path.moveTo(0, 0);
        for (Vertex vertex : concave) path.lineTo(vertex.x(), vertex.y());
        path.closePath();
        outside.subtract(new java.awt.geom.Area(path));
        assertTrue(outside.isEmpty());
        assertTrue(InnerFrameDecorator.frameArea(rectangle(), 50).isEmpty());
    }

    @Test void validatesColorInsetAndShape() {
        for (double inset : new double[]{0, -1, 51, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new InnerFrameDecorator(new Polygon(rectangle()), "red", inset));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new InnerFrameDecorator(new Polygon(rectangle()), "bad-color", 8));
        assertThrows(IllegalArgumentException.class,
                () -> new InnerFrameDecorator(new Circle(10, 10, 5, "red"), "red", 8));
    }

    @Test void combinesWithOtherDecoratorsAndCanBeRemovedAndUndone() {
        EditorModel model = new EditorModel();
        Settings style = new Settings();
        style.innerFrame = true; style.innerFrameColor = "green"; style.innerFrameInset = 12;
        style.shadow = true;
        model.addPolygon(rectangle(), style);
        Settings actual = Settings.from(model.getSelected(), new Settings());
        assertTrue(actual.fill && actual.border && actual.shadow && actual.innerFrame);
        assertEquals("green", actual.innerFrameColor); assertEquals(12, actual.innerFrameInset);
        style.innerFrame = false;
        model.applyStyle(style);
        assertFalse(Settings.from(model.getSelected(), new Settings()).innerFrame);
        model.undo();
        actual = Settings.from(model.getDrawing().getShapes().getFirst(), new Settings());
        assertTrue(actual.innerFrame); assertEquals(12, actual.innerFrameInset);
        model.redo();
        assertFalse(Settings.from(model.getDrawing().getShapes().getFirst(), new Settings()).innerFrame);
    }

    @Test void savesAndRestoresFrameAndSettings() throws Exception {
        Path directory = Path.of("target", "frame-tests"); Files.createDirectories(directory);
        Drawing drawing = new Drawing();
        Settings style = drawing.getSettings();
        style.innerFrame = true; style.innerFrameColor = "#aa33cc80"; style.innerFrameInset = 13;
        style.shadow = true;
        drawing.add(style.decorate(new Polygon(rectangle())));
        DrawingStore store = new DrawingStore();
        Path file = directory.resolve("frame.ser");
        store.save(drawing, file);
        Drawing restored = store.load(file);
        Settings actual = Settings.from(restored.getShapes().getFirst(), new Settings());
        assertTrue(actual.innerFrame && actual.fill && actual.border && actual.shadow);
        assertEquals(style.innerFrameColor, actual.innerFrameColor);
        assertEquals(13, actual.innerFrameInset);
        assertEquals(style.innerFrameColor, restored.getSettings().innerFrameColor);
        assertEquals(13, restored.getSettings().innerFrameInset);
        assertTrue(restored.getSettings().innerFrame);
        assertEquals(rectangle(), restored.getShapes().getFirst().getVertices());
    }

    @Test void initializesFrameDefaultsForOlderSettings() throws Exception {
        Path directory = Path.of("target", "frame-tests"); Files.createDirectories(directory);
        Drawing drawing = new Drawing();
        drawing.getSettings().innerFrameColor = null; // Так выглядит отсутствующее поле старого SER.
        drawing.getSettings().innerFrameInset = 0;
        DrawingStore store = new DrawingStore();
        Path file = directory.resolve("legacy-settings.ser");
        store.save(drawing, file);
        Settings restored = store.load(file).getSettings();
        assertFalse(restored.innerFrame); assertEquals("#dc2626", restored.innerFrameColor);
        assertEquals(8, restored.innerFrameInset);
    }

    @Test void includesFrameInExistingSvgAndJsonExports() throws Exception {
        Path directory = Path.of("target", "export-tests"); Files.createDirectories(directory);
        Drawing drawing = new Drawing();
        drawing.getSettings().innerFrame = true;
        drawing.getSettings().innerFrameInset = 10;
        drawing.getSettings().innerFrameColor = "#aa33cc";
        drawing.add(drawing.getSettings().decorate(new Polygon(rectangle())));
        DrawingExporter exporter = new DrawingExporter();
        Path svg = directory.resolve("frame.svg"), json = directory.resolve("frame.json");
        exporter.export(drawing, new SvgBuilder(svg));
        exporter.export(drawing, new JsonBuilder(json));
        assertTrue(Files.readString(svg).contains("<path fill=\"none\" stroke-width=\"2\" stroke=\"#aa33cc\""));
        assertTrue(Files.readString(svg).contains("M30.0 30.0"));
        assertTrue(Files.readString(json).contains("\"innerFrame\":{\"color\":\"#aa33ccff\",\"inset\":10.0}"));
    }
}
