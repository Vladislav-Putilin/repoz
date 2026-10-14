package com.example.repoz2;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import java.io.Serial;

public class ShadowDecorator extends ShapeDecorator {
    @Serial private static final long serialVersionUID = 1L;
    private final String color;
    private final double offsetX, offsetY;

    public ShadowDecorator(Shape shape, String color, double offsetX, double offsetY) {
        super(shape);
        Color.web(color);
        if (!Double.isFinite(offsetX) || !Double.isFinite(offsetY)) {
            throw new IllegalArgumentException("Неверное смещение тени");
        }
        this.color = color;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    public String getColor() { return color; }
    public double getOffsetX() { return offsetX; }
    public double getOffsetY() { return offsetY; }

    @Override protected void drawShadow(GraphicsContext graphics) {
        super.drawShadow(graphics);
        graphics.save();
        graphics.translate(offsetX, offsetY);
        graphics.setFill(Color.web(color));
        Polygon polygon = polygon();
        graphics.fillPolygon(polygon.xs(), polygon.ys(), polygon.getVertices().size());
        graphics.restore();
    }

    @Override public ShadowDecorator copy() {
        return new ShadowDecorator(shape.copy(), color, offsetX, offsetY);
    }
}
