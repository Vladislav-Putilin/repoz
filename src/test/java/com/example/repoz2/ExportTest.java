package com.example.repoz2;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ExportTest {
    private final Path directory = Path.of("target", "export-tests");
    private final DrawingExporter exporter = new DrawingExporter();

    ExportTest() throws IOException { Files.createDirectories(directory); }

    private Drawing sample() {
        Drawing drawing = new Drawing();
        drawing.add(new Point(20, 30, 14, "red"));
        drawing.add(new Square(80, 90, 16, "green"));
        Settings style = drawing.getSettings();
        style.shadow = true; style.shadowX = -5; style.shadowY = 8;
        style.shadowColor = "#00000040"; style.fillColor = "#ff000080"; style.borderWidth = 4;
        drawing.add(style.decorate(new Polygon(EditorModelTest.triangle())));
        drawing.add(new Circle(200, 150, 30, "blue"));
        return drawing;
    }

    @Test void producesIndependentFileTypesFromSameDrawing() throws Exception {
        Drawing drawing = sample();
        SvgFile svg = exporter.export(drawing, new SvgBuilder(directory.resolve("drawing.svg")));
        JsonFile json = exporter.export(drawing, new JsonBuilder(directory.resolve("drawing.json")));
        assertEquals(Object.class, SvgFile.class.getSuperclass());
        assertEquals(Object.class, JsonFile.class.getSuperclass());
        assertTrue(Files.size(svg.path()) > 0); assertTrue(Files.size(json.path()) > 0);
        assertEquals(4, drawing.getShapes().size());
        assertEquals(20, ((Pixel) drawing.getShapes().getFirst()).getX());
        assertEquals(EditorModelTest.triangle(), ((ShapeDecorator) drawing.getShapes().get(2)).polygon().getVertices());
    }

    @Test void preservesGeometryStylesAndLayerOrderInSvg() throws Exception {
        Path path = directory.resolve("styles.svg");
        exporter.export(sample(), new SvgBuilder(path));
        String svg = Files.readString(path);
        assertTrue(svg.contains("cx=\"20.0\" cy=\"30.0\" r=\"7.0\""));
        assertTrue(svg.contains("x=\"72.0\" y=\"82.0\" width=\"16.0\""));
        assertTrue(svg.contains("points=\"15.0,28.0 115.0,28.0 65.0,108.0 ")); // тень
        assertTrue(svg.contains("points=\"20.0,20.0 120.0,20.0 70.0,100.0 "));
        assertTrue(svg.contains("stroke-width=\"4.0\""));
        assertTrue(svg.contains("fill-opacity=\""));
        assertTrue(svg.indexOf("cx=\"20.0\"") < svg.indexOf("<polygon"));
        assertTrue(svg.indexOf("<polygon") < svg.indexOf("cx=\"200.0\""));
        assertTrue(svg.endsWith("</svg>\n"));
    }

    @Test void writesStructuredJsonWithOptionalStyles() throws Exception {
        Path path = directory.resolve("styles.json");
        Drawing drawing = sample();
        drawing.add(new Polygon(EditorModelTest.triangle()));
        exporter.export(drawing, new JsonBuilder(path));
        String json = Files.readString(path);
        assertTrue(json.contains("\"type\":\"point\",\"x\":20.0,\"y\":30.0,\"size\":14.0"));
        assertTrue(json.contains("\"vertices\":[{\"x\":20.0,\"y\":20.0}"));
        assertTrue(json.contains("\"fill\":\"#ff000080\""));
        assertTrue(json.contains("\"width\":4.0"));
        assertTrue(json.contains("\"shadow\":{\"color\":\"#00000040\",\"x\":-5.0,\"y\":8.0}"));
        assertTrue(json.contains("\"fill\":null,\"border\":null,\"shadow\":null"));
        assertTrue(json.indexOf("\"point\"") < json.indexOf("\"square\""));
        assertTrue(json.indexOf("\"polygon\"") < json.indexOf("\"circle\""));
    }

    @Test void handlesEmptyDrawingAndEveryCombinationOfDecorators() throws Exception {
        exporter.export(new Drawing(), new JsonBuilder(directory.resolve("empty.json")));
        exporter.export(new Drawing(), new SvgBuilder(directory.resolve("empty.svg")));
        Drawing drawing = new Drawing();
        for (int mask = 0; mask < 8; mask++) {
            Settings style = new Settings();
            style.fill = (mask & 1) != 0; style.border = (mask & 2) != 0; style.shadow = (mask & 4) != 0;
            drawing.add(style.decorate(new Polygon(EditorModelTest.triangle())));
        }
        exporter.export(drawing, new JsonBuilder(directory.resolve("combinations.json")));
        exporter.export(drawing, new SvgBuilder(directory.resolve("combinations.svg")));
        assertTrue(Files.readString(directory.resolve("combinations.svg")).contains("stroke-dasharray=\"3 3\""));
    }

    @Test void processesObjectsInOrderAndAllowsAnotherProductWithoutChangingModel() throws Exception {
        List<String> events = new ArrayList<>();
        ExportBuilder<String> builder = new ExportBuilder<>() {
            @Override public void begin(Settings settings) { events.add("begin"); }
            @Override public void addPixel(String type, double x, double y, double size, String color) { events.add(type); }
            @Override public void addPolygon(List<Vertex> vertices, Settings style) {
                assertEquals(EditorModelTest.triangle(), vertices); assertTrue(style.shadow);
                events.add("polygon");
            }
            @Override public String finish() { events.add("finish"); return "another product"; }
            @Override public void close() { events.add("close"); }
        };
        assertEquals("another product", exporter.export(sample(), builder));
        assertEquals(List.of("begin", "point", "square", "polygon", "circle", "finish", "close"), events);
    }

    @Test void closesBuilderWhenWritingFails() {
        boolean[] closed = {false};
        ExportBuilder<String> builder = new ExportBuilder<>() {
            @Override public void begin(Settings settings) { }
            @Override public void addPixel(String type, double x, double y, double size, String color) throws IOException {
                throw new IOException("write failed");
            }
            @Override public void addPolygon(List<Vertex> vertices, Settings style) { fail("Не должны продолжать после ошибки"); }
            @Override public String finish() { fail("Не должны завершать после ошибки"); return ""; }
            @Override public void close() { closed[0] = true; }
        };
        assertThrows(IOException.class, () -> exporter.export(sample(), builder));
        assertTrue(closed[0]);
    }

    @Test void streamsLargeDrawing() throws Exception {
        Drawing drawing = new Drawing();
        for (int i = 0; i < 10_000; i++) drawing.add(new Point(i % 900, i % 520, 4, "black"));
        Path path = directory.resolve("large.json");
        exporter.export(drawing, new JsonBuilder(path));
        assertTrue(Files.size(path) > 500_000);
        // Проверяем отсутствие обрезанного последнего объекта без чтения всего файла.
        try (var lines = Files.lines(path)) {
            assertEquals(10_000, lines.filter(line -> line.contains("\"type\":\"point\"")).count());
        }
    }
}
