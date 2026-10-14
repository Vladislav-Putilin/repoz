package com.example.repoz2;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import java.io.Serial;

public class FillDecorator extends ShapeDecorator {
    @Serial private static final long serialVersionUID = 1L;
    private final String color;

    public FillDecorator(Shape shape, String color) {
        super(shape);
        Color.web(color);
        this.color = color;
    }

    public String getColor() { return color; }

    @Override protected void drawFill(GraphicsContext graphics) {
        super.drawFill(graphics);
        graphics.setFill(Color.web(color));
        Polygon polygon = polygon();
        graphics.fillPolygon(polygon.xs(), polygon.ys(), polygon.getVertices().size());
    }

    @Override public FillDecorator copy() { return new FillDecorator(shape.copy(), color); }
}
