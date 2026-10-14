package com.example.repoz2;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import java.io.Serial;

public class BorderDecorator extends ShapeDecorator {
    @Serial private static final long serialVersionUID = 1L;
    private final String color;
    private final double width;

    public BorderDecorator(Shape shape, String color, double width) {
        super(shape);
        Color.web(color);
        if (!Double.isFinite(width) || width <= 0) throw new IllegalArgumentException("Неверная толщина");
        this.color = color;
        this.width = width;
    }

    public String getColor() { return color; }
    public double getWidth() { return width; }

    @Override protected void drawBorder(GraphicsContext graphics) {
        super.drawBorder(graphics);
        graphics.setStroke(Color.web(color));
        graphics.setLineWidth(width);
        Polygon polygon = polygon();
        graphics.strokePolygon(polygon.xs(), polygon.ys(), polygon.getVertices().size());
    }

    @Override public BorderDecorator copy() { return new BorderDecorator(shape.copy(), color, width); }
}
