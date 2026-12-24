package com.example.repoz2;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import java.io.Serial;
import java.util.List;

public abstract class ShapeDecorator implements Shape {
    @Serial private static final long serialVersionUID = 1L;
    protected final Shape shape;

    protected ShapeDecorator(Shape shape) {
        this.shape = shape;
        if (shape.getVertices().size() < 3) {
            throw new IllegalArgumentException("Оформление применяется к полигону");
        }
    }

    public Shape getShape() { return shape; }

    @Override public List<Vertex> getVertices() { return shape.getVertices(); }
    @Override public double getArea() { return shape.getArea(); }

    protected double[] xs() { return getVertices().stream().mapToDouble(Vertex::x).toArray(); }
    protected double[] ys() { return getVertices().stream().mapToDouble(Vertex::y).toArray(); }

    // Рамка рисуется последней, поверх заливки и контура.
    @Override public void draw(GraphicsContext graphics) {
        drawShadow(graphics);
        drawFill(graphics);
        drawBorder(graphics);
        drawFrame(graphics);
    }

    protected void drawShadow(GraphicsContext graphics) {
        if (shape instanceof ShapeDecorator decorator) decorator.drawShadow(graphics);
    }

    protected void drawFill(GraphicsContext graphics) {
        if (shape instanceof ShapeDecorator decorator) decorator.drawFill(graphics);
    }

    protected void drawBorder(GraphicsContext graphics) {
        if (shape instanceof ShapeDecorator decorator) decorator.drawBorder(graphics);
    }

    protected void drawFrame(GraphicsContext graphics) {
        if (shape instanceof ShapeDecorator decorator) decorator.drawFrame(graphics);
    }

    @Override public boolean contains(double x, double y) { return shape.contains(x, y); }
    @Override public Rectangle2D bounds() { return shape.bounds(); }
    @Override public void move(double dx, double dy) { shape.move(dx, dy); }
}
