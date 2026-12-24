package com.example.repoz2;

import javafx.scene.paint.Color;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class JsonBuilder implements ExportBuilder<JsonFile> {
    private final Path path;
    private final BufferedWriter writer;
    private boolean first = true;

    public JsonBuilder(Path path) throws IOException {
        this.path = path;
        writer = Files.newBufferedWriter(path);
    }

    @Override public void begin(Settings settings) throws IOException {
        writer.write("{\"width\":900,\"height\":520,\"background\":");
        color(settings.backgroundColor);
        writer.write(",\"objects\":[\n");
    }

    @Override public void addPixel(String type, double x, double y, double size, String color) throws IOException {
        separator();
        // type приходит из DrawingExporter: только point, circle или square.
        writer.write("{\"type\":\"" + type + "\",\"x\":" + x + ",\"y\":" + y
                + ",\"size\":" + size + ",\"color\":");
        color(color);
        writer.write("}");
    }

    @Override public void addPolygon(List<Vertex> vertices, Settings style) throws IOException {
        separator();
        writer.write("{\"type\":\"polygon\",\"vertices\":[");
        for (int i = 0; i < vertices.size(); i++) {
            if (i > 0) writer.write(",");
            Vertex vertex = vertices.get(i);
            writer.write("{\"x\":" + vertex.x() + ",\"y\":" + vertex.y() + "}");
        }
        writer.write("],\"fill\":");
        if (style.fill) color(style.fillColor); else writer.write("null");
        writer.write(",\"border\":");
        if (style.border) {
            writer.write("{\"color\":"); color(style.borderColor);
            writer.write(",\"width\":" + style.borderWidth + "}");
        } else writer.write("null");
        writer.write(",\"shadow\":");
        if (style.shadow) {
            writer.write("{\"color\":"); color(style.shadowColor);
            writer.write(",\"x\":" + style.shadowX + ",\"y\":" + style.shadowY + "}");
        } else writer.write("null");
        writer.write(",\"innerFrame\":");
        if (style.innerFrame) {
            writer.write("{\"color\":"); color(style.innerFrameColor);
            writer.write(",\"inset\":" + style.innerFrameInset + "}");
        } else writer.write("null");
        writer.write("}");
    }

    private void color(String color) throws IOException {
        // Нормализованный цвет содержит только # и шестнадцатеричные цифры.
        writer.write("\"" + Color.web(color).toString().replace("0x", "#") + "\"");
    }

    private void separator() throws IOException {
        if (!first) writer.write(",\n");
        first = false;
    }

    @Override public JsonFile finish() throws IOException {
        writer.write("\n]}\n");
        writer.flush();
        return new JsonFile(path);
    }

    @Override public void close() throws IOException { writer.close(); }
}
