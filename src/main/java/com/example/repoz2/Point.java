package com.example.repoz2;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import java.io.Serial;

public class Point extends Pixel {
    @Serial private static final long serialVersionUID = 1L;
    public Point(double x, double y, String color) { this(x, y, 3, color); }
    public Point(double x, double y, double size, String color) { super(x, y, size, color); }

    @Override public void draw(GraphicsContext graphics) {
        graphics.setFill(Color.web(color));
        graphics.fillOval(x - size / 2, y - size / 2, size, size);
    }

    @Override public boolean contains(double px, double py) {
        return Math.hypot(px - x, py - y) <= size / 2;
    }

    @Override public Point copy() { return new Point(x, y, size, color); }
    @Override public double getArea() { return Math.PI * size * size / 4; }
}
