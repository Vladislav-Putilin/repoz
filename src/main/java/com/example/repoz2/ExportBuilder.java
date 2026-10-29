package com.example.repoz2;

import java.io.IOException;
import java.util.List;

/** Строитель: получает данные по шагам, не обходя Drawing самостоятельно. */
public interface ExportBuilder<T> extends AutoCloseable {
    void begin(Settings settings) throws IOException;
    void addPixel(String type, double x, double y, double size, String color) throws IOException;
    void addPolygon(List<Vertex> vertices, Settings style) throws IOException;
    T finish() throws IOException;
    @Override void close() throws IOException;
}
