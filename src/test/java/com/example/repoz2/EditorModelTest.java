package com.example.repoz2;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class EditorModelTest {
    static List<Vertex> triangle() {
        return List.of(new Vertex(20, 20), new Vertex(120, 20), new Vertex(70, 100));
    }

    @Test void calculatesConcavePolygonAreaInEitherVertexOrder() {
        List<Vertex> vertices = List.of(new Vertex(0, 0), new Vertex(4, 0),
                new Vertex(4, 4), new Vertex(2, 2), new Vertex(0, 4));
        Shape polygon = new Polygon(vertices);
        Shape reversed = new Polygon(vertices.reversed());
        assertEquals(12, polygon.getArea(), 0.000001);
        assertEquals(polygon.getArea(), reversed.getArea(), 0.000001);
        polygon.move(100, -20);
        assertEquals(12, polygon.getArea(), 0.000001);
        assertThrows(UnsupportedOperationException.class, () -> polygon.getVertices().clear());
    }

    @Test void delegatesGeometryThroughDecoratorsAndPreservesItInHistory() {
        EditorModel model = new EditorModel();
        Settings settings = new Settings();
        settings.shadow = true;
        model.addPolygon(triangle(), settings);
        Shape decorated = model.getSelected();
        assertEquals(triangle(), decorated.getVertices());
        assertEquals(4000, decorated.getArea(), 0.000001);
        model.moveSelected(10, 20);
        assertEquals(new Vertex(30, 40), model.getSelected().getVertices().getFirst());
        assertEquals(4000, model.getSelected().getArea(), 0.000001);
        model.undo();
        Shape restored = model.getDrawing().getShapes().getFirst();
        assertEquals(triangle(), restored.getVertices());
        assertEquals(4000, restored.getArea(), 0.000001);
        assertTrue(Settings.from(restored, new Settings()).shadow);
    }

    @Test void storesMixedElementsAndClearsThem() {
        EditorModel model = new EditorModel();
        for (Tool tool : List.of(Tool.POINT, Tool.CIRCLE, Tool.SQUARE)) {
            model.setTool(tool); model.addPixel(20, 30);
        }
        model.addPolygon(triangle());
        assertEquals(4, model.getDrawing().getShapes().size());
        assertInstanceOf(Point.class, model.getDrawing().getShapes().get(0));
        assertInstanceOf(Circle.class, model.getDrawing().getShapes().get(1));
        assertInstanceOf(Square.class, model.getDrawing().getShapes().get(2));
        model.clear(); assertTrue(model.getDrawing().getShapes().isEmpty());
        model.undo(); assertEquals(4, model.getDrawing().getShapes().size());
    }

    @Test void validatesPolygonAndCopiesVertices() {
        assertThrows(IllegalArgumentException.class, () -> new Polygon(List.of(new Vertex(0, 0))));
        assertThrows(IllegalArgumentException.class, () -> new Polygon(List.of(
                new Vertex(0, 0), new Vertex(10, 10), new Vertex(20, 20))));
        Polygon polygon = new Polygon(triangle());
        assertEquals(triangle(), polygon.getVertices());
        assertTrue(polygon.contains(70, 50));
        assertTrue(polygon.contains(70, 20));
        assertFalse(polygon.contains(22, 95));
        Polygon copy = polygon.copy(); copy.move(10, 0);
        assertEquals(new Vertex(20, 20), polygon.getVertices().getFirst());
        assertEquals(new Vertex(30, 20), copy.getVertices().getFirst());
    }

    @Test void treatsStrokeAsOneUndoableAction() {
        EditorModel model = new EditorModel();
        model.beginGesture();
        for (int i = 0; i < 50; i++) model.addPixel(i, 10);
        model.endGesture();
        model.addPixel(60, 10);
        model.undo(); assertEquals(50, model.getDrawing().getShapes().size());
        model.undo(); assertTrue(model.getDrawing().getShapes().isEmpty());
        model.redo(); assertEquals(50, model.getDrawing().getShapes().size());
        model.redo(); assertEquals(51, model.getDrawing().getShapes().size());
    }

    @Test void resetsRedoAfterNewActionAndSupportsEmptyHistory() {
        EditorModel model = new EditorModel();
        model.undo(); model.redo();
        model.addPixel(1, 1); model.undo();
        assertTrue(model.getHistory().canRedo());
        model.addPixel(2, 2); assertFalse(model.getHistory().canRedo());
    }

    @Test void selectsTopObjectMovesDeletesAndUndoes() {
        EditorModel model = new EditorModel();
        model.setTool(Tool.SQUARE);
        model.addPixel(30, 30); model.addPixel(30, 30);
        assertSame(model.getDrawing().getShapes().getLast(), model.select(30, 30));
        model.beginGesture(); model.moveSelected(10, 0); model.moveSelected(0, 20); model.endGesture();
        assertTrue(model.getSelected().contains(40, 50));
        model.undo();
        assertEquals(30, ((Pixel) model.getDrawing().getShapes().getLast()).getX());
        model.select(30, 30); model.deleteSelected();
        assertEquals(1, model.getDrawing().getShapes().size());
        model.undo(); assertEquals(2, model.getDrawing().getShapes().size());
        assertNull(model.select(800, 500));
    }

    @Test void editsStyleAndRestoresPreviousStyle() {
        EditorModel model = new EditorModel(); model.addPolygon(triangle());
        Settings settings = model.getDrawing().getSettings().copy();
        settings.fillColor = "#ff0000"; settings.shadow = true; settings.shadowX = -4;
        model.applyStyle(settings);
        Settings actual = Settings.from(model.getSelected(), new Settings());
        assertEquals("#ff0000", actual.fillColor); assertTrue(actual.shadow); assertEquals(-4, actual.shadowX);
        model.undo();
        actual = Settings.from(model.getDrawing().getShapes().getFirst(), new Settings());
        assertEquals("#93c5fd", actual.fillColor); assertFalse(actual.shadow);
        model.redo();
        assertTrue(Settings.from(model.getDrawing().getShapes().getFirst(), new Settings()).shadow);
    }

    @Test void settingsAreUndoableAndCopied() {
        EditorModel model = new EditorModel();
        Settings settings = new Settings(); settings.backgroundColor = "yellow"; settings.brushSize = 20;
        model.changeSettings(settings); settings.brushSize = 30;
        assertEquals(20, model.getDrawing().getSettings().brushSize);
        model.undo(); assertEquals("#ffffff", model.getDrawing().getSettings().backgroundColor);
        model.redo(); assertEquals("yellow", model.getDrawing().getSettings().backgroundColor);
        model.setTool(Tool.CIRCLE); model.addPixel(10, 10);
        assertEquals(20, ((Pixel) model.getDrawing().getShapes().getFirst()).getSize());
    }

    @Test void createsNewDrawing() {
        EditorModel model = new EditorModel(); model.addPolygon(triangle());
        model.newDrawing();
        assertTrue(model.getDrawing().getShapes().isEmpty());
        assertFalse(model.getHistory().canUndo()); assertNull(model.getSelected());
    }

    @Test void storesAllEightCombinationsOfDecorators() {
        for (int mask = 0; mask < 8; mask++) {
            Settings settings = new Settings();
            settings.fill = (mask & 1) != 0; settings.border = (mask & 2) != 0; settings.shadow = (mask & 4) != 0;
            Shape shape = settings.decorate(new Polygon(triangle()));
            Settings actual = Settings.from(shape, new Settings());
            assertEquals(settings.fill, actual.fill); assertEquals(settings.border, actual.border);
            assertEquals(settings.shadow, actual.shadow); assertTrue(shape.contains(70, 50));
            assertEquals(triangle(), shape.getVertices());
            assertEquals(4000, shape.getArea(), 0.000001);
            Shape copy = shape.copy(); copy.move(100, 0);
            assertEquals(20, shape.bounds().getMinX()); assertEquals(120, copy.bounds().getMinX());
        }
    }
}
