package com.example.repoz2;

import javafx.scene.canvas.Canvas;
import javafx.scene.paint.Color;
import java.util.List;

/** Холст только отображает модель, не создавая конкретные фигуры. */
public class DrawingCanvas extends Canvas {
    public DrawingCanvas() { super(900, 520); setId("drawing-canvas"); }

    public void render(Drawing drawing, Shape selected, List<Vertex> draft) {
        var graphics = getGraphicsContext2D();
        graphics.clearRect(0, 0, getWidth(), getHeight());
        graphics.setFill(Color.web(drawing.getSettings().backgroundColor));
        graphics.fillRect(0, 0, getWidth(), getHeight());
        for (Shape shape : drawing.getShapes()) {
            graphics.save();
            shape.draw(graphics);
            graphics.restore();
        }
        if (selected != null) {
            var bounds = selected.bounds();
            graphics.setStroke(Color.DODGERBLUE);
            graphics.setLineWidth(1);
            graphics.setLineDashes(5, 4);
            graphics.strokeRect(bounds.getMinX() - 4, bounds.getMinY() - 4,
                    bounds.getWidth() + 8, bounds.getHeight() + 8);
            graphics.setLineDashes();
        }
        graphics.setStroke(Color.GRAY);
        graphics.setLineWidth(1);
        graphics.setFill(Color.DODGERBLUE);
        for (int i = 0; i < draft.size(); i++) {
            Vertex vertex = draft.get(i);
            graphics.fillOval(vertex.x() - 3, vertex.y() - 3, 6, 6);
            if (i > 0) {
                Vertex previous = draft.get(i - 1);
                graphics.strokeLine(previous.x(), previous.y(), vertex.x(), vertex.y());
            }
        }
    }
}
