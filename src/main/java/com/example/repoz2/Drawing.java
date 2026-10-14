package com.example.repoz2;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Drawing implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private final List<Shape> shapes = new ArrayList<>();
    private Settings settings = new Settings();

    public List<Shape> getShapes() { return Collections.unmodifiableList(shapes); }
    public Settings getSettings() { return settings; }
    public void setSettings(Settings settings) { this.settings = settings.copy(); }
    public void add(Shape shape) { shapes.add(java.util.Objects.requireNonNull(shape)); }
    public void remove(int index) { shapes.remove(index); }
    public void replace(int index, Shape shape) { shapes.set(index, shape); }
    public void clear() { shapes.clear(); }

    public Drawing copy() {
        Drawing result = new Drawing();
        result.settings = settings.copy();
        for (Shape shape : shapes) result.add(shape.copy());
        return result;
    }
}
