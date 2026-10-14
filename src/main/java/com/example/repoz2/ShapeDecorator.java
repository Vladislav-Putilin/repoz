package com.example.repoz2;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import java.io.Serial;

public abstract class ShapeDecorator implements Shape {
    @Serial private static final long serialVersionUID = 1L;
    protected final Shape shape;

    protected ShapeDecorator(Shape shape) {
        this.shape = shape;
        polygon(); // Декораторы оформления применяются к полигонам.
    }

    public Shape getShape() { return shape; }

    public Polygon polygon() {
        Shape current = shape;
        while (current instanceof ShapeDecorator decorator) current = decorator.shape;
        if (current instanceof Polygon polygon) return polygon;
        throw new IllegalArgumentException("Оформление применяется к полигону");
    }

    // Три прохода сохраняют порядок слоёв при любом порядке обёрток.
    @Override public void draw(GraphicsContext graphics) {
        drawShadow(graphics);
        drawFill(graphics);
        drawBorder(graphics);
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

    @Override public boolean contains(double x, double y) { return shape.contains(x, y); }
    @Override public Rectangle2D bounds() { return shape.bounds(); }
    @Override public void move(double dx, double dy) { shape.move(dx, dy); }
}
