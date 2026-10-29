package com.example.repoz2;

import java.io.IOException;

/** Директор: один обход снизу вверх для любого формата экспорта. */
public class DrawingExporter {
    public <T> T export(Drawing drawing, ExportBuilder<T> builder) throws IOException {
        try (builder) {
            builder.begin(drawing.getSettings());
            for (Shape shape : drawing.getShapes()) {
                if (shape instanceof Pixel pixel) {
                    String type = pixel instanceof Square ? "square"
                            : pixel instanceof Point ? "point" : "circle";
                    builder.addPixel(type, pixel.getX(), pixel.getY(), pixel.getSize(), pixel.getColor());
                } else {
                    Polygon polygon = shape instanceof Polygon p ? p : ((ShapeDecorator) shape).polygon();
                    builder.addPolygon(polygon.getVertices(), Settings.from(shape, drawing.getSettings()));
                }
            }
            return builder.finish();
        }
    }
}
