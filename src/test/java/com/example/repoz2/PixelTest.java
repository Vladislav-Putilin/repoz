package com.example.repoz2;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PixelTest {
    private final PixelFactory factory = new PixelFactory();

    @Test void calculatesAreaThroughCommonShapeType() {
        Shape point = new Point(0, 0, 4, "red");
        Shape circle = new Circle(10, 10, 10, "blue");
        Shape square = new Square(20, 20, 5, "green");
        assertEquals(4 * Math.PI, point.getArea(), 0.000001);
        assertEquals(25 * Math.PI, circle.getArea(), 0.000001);
        assertEquals(25, square.getArea(), 0.000001);
        assertTrue(point.getVertices().isEmpty());
        assertTrue(circle.getVertices().isEmpty());
        assertTrue(square.getVertices().isEmpty());
    }

    @Test void createsPointCircleAndSquare() {
        Pixel point = factory.create(Tool.POINT, 20, 30, 10, "red");
        assertInstanceOf(Point.class, point);
        assertEquals(20, point.getX()); assertEquals(30, point.getY());
        assertEquals(10, point.getSize()); assertEquals("red", point.getColor());
        Pixel circle = factory.create(Tool.CIRCLE, 40, 50, 18, "blue");
        assertInstanceOf(Circle.class, circle);
        assertEquals(18, circle.bounds().getWidth());
        assertTrue(circle.contains(48, 50)); assertFalse(circle.contains(49, 59));
        Pixel square = factory.create(Tool.SQUARE, 60, 70, 16, "green");
        assertInstanceOf(Square.class, square);
        assertEquals(16, square.getSize()); assertTrue(square.contains(68, 78));
    }

    @Test void pointUsesSelectedSizeAndKeepsItWhenCopied() {
        Pixel point = factory.create(Tool.POINT, 50, 50, 24, "blue");
        assertEquals(24, point.getSize());
        assertEquals(24, ((Pixel) point.copy()).getSize());
        assertTrue(point.contains(60, 50));
        assertFalse(point.contains(63, 50));
    }

    @Test void rejectsUnknownToolAndInvalidData() {
        for (Tool tool : new Tool[]{null, Tool.SELECT, Tool.POLYGON}) {
            assertThrows(IllegalArgumentException.class, () -> factory.create(tool, 0, 0, 10, "red"));
        }
        assertThrows(IllegalArgumentException.class, () -> new Circle(0, 0, 0, "red"));
        assertThrows(IllegalArgumentException.class, () -> new Square(0, 0, -1, "red"));
        assertThrows(IllegalArgumentException.class, () -> new Point(Double.NaN, 0, "red"));
        assertThrows(IllegalArgumentException.class, () -> new Point(0, Double.POSITIVE_INFINITY, "red"));
        assertThrows(IllegalArgumentException.class, () -> new Point(0, 0, "unknown-color"));
    }

    @Test void handlesOriginNegativeAndCanvasBoundaryCoordinates() {
        // Отрицательные конечные координаты допустимы; Canvas обрежет невидимую часть.
        for (double coordinate : new double[]{0, -10, 520, 900}) {
            Pixel pixel = new Circle(coordinate, coordinate, 10, "red");
            assertEquals(coordinate, pixel.getX()); assertTrue(pixel.contains(coordinate, coordinate));
        }
    }

    @Test void processesCommonAbstractPixelType() {
        List<Pixel> pixels = List.of(new Point(10, 20, "red"),
                new Circle(10, 20, 12, "blue"), new Square(10, 20, 12, "green"));
        for (Pixel pixel : pixels) {
            Shape copy = pixel.copy();
            copy.move(5, 7);
            assertTrue(copy.contains(15, 27));
            assertEquals(10, pixel.getX()); // Прототип не разделяет изменяемую геометрию.
        }
    }
}
