package com.example.repoz2;

import javafx.scene.paint.Color;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class SvgBuilder implements ExportBuilder<SvgFile> {
    private final Path path;
    private final BufferedWriter writer;

    public SvgBuilder(Path path) throws IOException {
        this.path = path;
        writer = Files.newBufferedWriter(path);
    }

    @Override public void begin(Settings settings) throws IOException {
        writer.write("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"900\" height=\"520\" viewBox=\"0 0 900 520\">\n");
        writer.write("<rect width=\"900\" height=\"520\"");
        paint("fill", settings.backgroundColor);
        writer.write("/>\n");
    }

    @Override public void addPixel(String type, double x, double y, double size, String color) throws IOException {
        if (type.equals("square")) {
            writer.write("<rect x=\"" + (x - size / 2) + "\" y=\"" + (y - size / 2)
                    + "\" width=\"" + size + "\" height=\"" + size + "\"");
        } else {
            writer.write("<circle cx=\"" + x + "\" cy=\"" + y + "\" r=\"" + size / 2 + "\"");
        }
        paint("fill", color);
        writer.write("/>\n");
    }

    @Override public void addPolygon(List<Vertex> vertices, Settings style) throws IOException {
        if (style.shadow) {
            writer.write("<polygon");
            points(vertices, style.shadowX, style.shadowY);
            paint("fill", style.shadowColor);
            writer.write("/>\n");
        }
        writer.write("<polygon");
        points(vertices, 0, 0);
        if (style.fill) paint("fill", style.fillColor);
        else writer.write(" fill=\"none\"");
        if (style.border) {
            paint("stroke", style.borderColor);
            writer.write(" stroke-width=\"" + style.borderWidth + "\"");
        } else if (!style.fill && !style.shadow && !style.innerFrame) {
            writer.write(" stroke=\"gray\" stroke-dasharray=\"3 3\"");
        }
        writer.write("/>\n");
        if (style.innerFrame) {
            writer.write("<path fill=\"none\" stroke-width=\"2\"");
            paint("stroke", style.innerFrameColor);
            writer.write(" d=\"");
            var frame = InnerFrameDecorator.frameArea(vertices, style.innerFrameInset).getPathIterator(null, 0.1);
            double[] point = new double[6];
            while (!frame.isDone()) {
                switch (frame.currentSegment(point)) {
                    case java.awt.geom.PathIterator.SEG_MOVETO -> writer.write("M" + point[0] + " " + point[1] + " ");
                    case java.awt.geom.PathIterator.SEG_LINETO -> writer.write("L" + point[0] + " " + point[1] + " ");
                    case java.awt.geom.PathIterator.SEG_CLOSE -> writer.write("Z ");
                    default -> throw new IllegalStateException("Ожидался путь из отрезков");
                }
                frame.next();
            }
            writer.write("\"/>\n");
        }
    }

    private void points(List<Vertex> vertices, double dx, double dy) throws IOException {
        writer.write(" points=\"");
        for (Vertex vertex : vertices) {
            writer.write((vertex.x() + dx) + "," + (vertex.y() + dy) + " ");
        }
        writer.write("\"");
    }

    private void paint(String attribute, String color) throws IOException {
        Color value = Color.web(color);
        String rgb = "#" + value.toString().substring(2, 8);
        writer.write(" " + attribute + "=\"" + rgb + "\" " + attribute + "-opacity=\"" + value.getOpacity() + "\"");
    }

    @Override public SvgFile finish() throws IOException {
        writer.write("</svg>\n");
        writer.flush();
        return new SvgFile(path);
    }

    @Override public void close() throws IOException { writer.close(); }
}
