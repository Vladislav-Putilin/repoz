package com.example.repoz2;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;

public class Polygon implements Shape {
    @Serial private static final long serialVersionUID = 1L;
    private final List<Vertex> vertices;

    public Polygon(List<Vertex> vertices) {
        if (vertices.size() < 3) throw new IllegalArgumentException("Нужны хотя бы три вершины");
        this.vertices = new ArrayList<>(List.copyOf(vertices));
        if (Math.abs(signedArea()) < 0.01) {
            throw new IllegalArgumentException("Вершины не должны лежать на одной прямой");
        }
    }

    @Override public List<Vertex> getVertices() { return List.copyOf(vertices); }
    @Override public double getArea() { return Math.abs(signedArea()); }
    public double[] xs() { return vertices.stream().mapToDouble(Vertex::x).toArray(); }
    public double[] ys() { return vertices.stream().mapToDouble(Vertex::y).toArray(); }

    private double signedArea() {
        double area = 0;
        for (int i = 0; i < vertices.size(); i++) {
            Vertex a = vertices.get(i), b = vertices.get((i + 1) % vertices.size());
            area += a.x() * b.y() - b.x() * a.y();
        }
        return area / 2;
    }

    // Неоформленная геометрия видна как вспомогательный пунктирный каркас.
    @Override public void draw(GraphicsContext graphics) {
        graphics.save();
        graphics.setStroke(javafx.scene.paint.Color.GRAY);
        graphics.setLineWidth(1);
        graphics.setLineDashes(3, 3);
        graphics.strokePolygon(xs(), ys(), vertices.size());
        graphics.restore();
    }

    @Override public boolean contains(double x, double y) {
        boolean inside = false;
        for (int i = 0, j = vertices.size() - 1; i < vertices.size(); j = i++) {
            Vertex a = vertices.get(i), b = vertices.get(j);
            // Точки на ребре тоже считаются частью фигуры.
            double dx = b.x() - a.x(), dy = b.y() - a.y();
            double length = dx * dx + dy * dy;
            double t = length == 0 ? 0 : Math.max(0, Math.min(1,
                    ((x - a.x()) * dx + (y - a.y()) * dy) / length));
            if (Math.hypot(x - a.x() - t * dx, y - a.y() - t * dy) <= 3) return true;
            if ((a.y() > y) != (b.y() > y)
                    && x < (b.x() - a.x()) * (y - a.y()) / (b.y() - a.y()) + a.x()) {
                inside = !inside;
            }
        }
        return inside;
    }

    @Override public Rectangle2D bounds() {
        double minX = vertices.stream().mapToDouble(Vertex::x).min().orElseThrow();
        double minY = vertices.stream().mapToDouble(Vertex::y).min().orElseThrow();
        double maxX = vertices.stream().mapToDouble(Vertex::x).max().orElseThrow();
        double maxY = vertices.stream().mapToDouble(Vertex::y).max().orElseThrow();
        return new Rectangle2D(minX, minY, maxX - minX, maxY - minY);
    }

    @Override public void move(double dx, double dy) {
        vertices.replaceAll(v -> new Vertex(v.x() + dx, v.y() + dy));
    }

    @Override public Polygon copy() { return new Polygon(vertices); }
}
