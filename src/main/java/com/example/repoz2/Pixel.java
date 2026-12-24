package com.example.repoz2;

import javafx.geometry.Rectangle2D;
import javafx.scene.paint.Color;
import java.io.Serial;
import java.util.List;

public abstract class Pixel implements Shape {
    @Serial private static final long serialVersionUID = 1L;
    protected double x, y;
    protected final double size;
    // JavaFX Color не Serializable, поэтому цвет хранится строкой.
    protected final String color;

    protected Pixel(double x, double y, double size, String color) {
        if (!Double.isFinite(x) || !Double.isFinite(y)
                || !Double.isFinite(size) || size <= 0) {
            throw new IllegalArgumentException("Неверные координаты или размер");
        }
        Color.web(color);
        this.x = x;
        this.y = y;
        this.size = size;
        this.color = color;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getSize() { return size; }
    public String getColor() { return color; }

    @Override public List<Vertex> getVertices() { return List.of(); }

    @Override public Rectangle2D bounds() {
        return new Rectangle2D(x - size / 2, y - size / 2, size, size);
    }

    @Override public boolean contains(double px, double py) {
        return bounds().contains(px, py);
    }

    @Override public void move(double dx, double dy) { x += dx; y += dy; }
}
