package com.example.repoz2;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import java.awt.BasicStroke;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.io.Serial;
import java.util.List;

public class InnerFrameDecorator extends ShapeDecorator {
    @Serial private static final long serialVersionUID = 1L;
    private final String color;
    private final double inset;

    public InnerFrameDecorator(Shape shape, String color, double inset) {
        super(shape);
        Color.web(color);
        if (!Double.isFinite(inset) || inset < 1 || inset > 50) {
            throw new IllegalArgumentException("Отступ рамки должен быть от 1 до 50 пикселей");
        }
        this.color = color;
        this.inset = inset;
    }

    public String getColor() { return color; }
    public double getInset() { return inset; }

    /** Убираем из полигона полосу вдоль края; граница остатка — внутренняя рамка. */
    static Area frameArea(List<Vertex> vertices, double inset) {
        Path2D polygon = new Path2D.Double();
        polygon.moveTo(vertices.getFirst().x(), vertices.getFirst().y());
        for (int i = 1; i < vertices.size(); i++) {
            polygon.lineTo(vertices.get(i).x(), vertices.get(i).y());
        }
        polygon.closePath();
        Area inner = new Area(polygon);
        BasicStroke edge = new BasicStroke((float) (inset * 2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        inner.subtract(new Area(edge.createStrokedShape(polygon)));
        return inner;
    }

    @Override protected void drawFrame(GraphicsContext graphics) {
        super.drawFrame(graphics);
        graphics.save();
        graphics.setStroke(Color.web(color));
        graphics.setLineWidth(2);
        graphics.setLineDashes();
        graphics.beginPath();
        // Плоский путь состоит только из отрезков: кривые на вогнутых углах разбиты автоматически.
        PathIterator path = frameArea(getVertices(), inset).getPathIterator(null, 0.1);
        double[] point = new double[6];
        while (!path.isDone()) {
            switch (path.currentSegment(point)) {
                case PathIterator.SEG_MOVETO -> graphics.moveTo(point[0], point[1]);
                case PathIterator.SEG_LINETO -> graphics.lineTo(point[0], point[1]);
                case PathIterator.SEG_CLOSE -> graphics.closePath();
                default -> throw new IllegalStateException("Ожидался путь из отрезков");
            }
            path.next();
        }
        graphics.stroke();
        graphics.restore();
    }

    @Override public InnerFrameDecorator copy() {
        return new InnerFrameDecorator(shape.copy(), color, inset);
    }
}
