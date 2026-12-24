package com.example.repoz2;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import java.io.Serial;

public class Square extends Pixel {
    @Serial private static final long serialVersionUID = 1L;
    public Square(double x, double y, double side, String color) { super(x, y, side, color); }

    @Override public void draw(GraphicsContext graphics) {
        graphics.setFill(Color.web(color));
        graphics.fillRect(x - size / 2, y - size / 2, size, size);
    }

    @Override public Square copy() { return new Square(x, y, size, color); }
    @Override public double getArea() { return size * size; }
}
