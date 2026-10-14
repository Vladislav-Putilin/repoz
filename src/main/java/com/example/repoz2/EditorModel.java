package com.example.repoz2;

import java.util.List;

/** Операции редактора без зависимости от кнопок и событий JavaFX. */
public class EditorModel {
    private Drawing drawing = new Drawing();
    private final PixelFactory factory = new PixelFactory();
    private final History history = new History();
    private Tool tool = Tool.POINT;
    private int selected = -1;
    private boolean gesture, remembered;

    public Drawing getDrawing() { return drawing; }
    public History getHistory() { return history; }
    public Tool getTool() { return tool; }
    public void setTool(Tool tool) { this.tool = java.util.Objects.requireNonNull(tool); }
    public Shape getSelected() {
        return selected >= 0 && selected < drawing.getShapes().size() ? drawing.getShapes().get(selected) : null;
    }

    // Один штрих или перетаскивание — одно действие в истории.
    public void beginGesture() { gesture = true; remembered = false; }
    public void endGesture() { gesture = false; remembered = false; }
    private void rememberGesture() {
        if (!gesture || !remembered) { history.remember(drawing); remembered = true; }
    }

    public void addPixel(double x, double y) {
        Settings settings = drawing.getSettings();
        Pixel pixel = factory.create(tool, x, y, settings.brushSize, settings.brushColor);
        rememberGesture();
        drawing.add(pixel);
        selected = -1;
    }

    public void addPolygon(List<Vertex> vertices) {
        addPolygon(vertices, drawing.getSettings());
    }

    public void addPolygon(List<Vertex> vertices, Settings settings) {
        settings.validate();
        Shape shape = settings.decorate(new Polygon(vertices));
        history.remember(drawing);
        drawing.setSettings(settings);
        drawing.add(shape);
        selected = drawing.getShapes().size() - 1;
    }

    public Shape select(double x, double y) {
        selected = -1;
        for (int i = drawing.getShapes().size() - 1; i >= 0; i--) {
            if (drawing.getShapes().get(i).contains(x, y)) { selected = i; break; }
        }
        return getSelected();
    }

    public void moveSelected(double dx, double dy) {
        if (getSelected() == null || (dx == 0 && dy == 0)) return;
        rememberGesture();
        getSelected().move(dx, dy);
    }

    public void deleteSelected() {
        if (getSelected() == null) return;
        history.remember(drawing);
        drawing.remove(selected);
        selected = -1;
    }

    public void applyStyle(Settings settings) {
        settings.validate();
        Shape selectedShape = getSelected();
        Polygon polygon = selectedShape instanceof Polygon p ? p
                : selectedShape instanceof ShapeDecorator d ? d.polygon() : null;
        if (polygon == null) throw new IllegalArgumentException("Сначала выберите полигон");
        Shape replacement = settings.decorate(polygon.copy());
        history.remember(drawing);
        drawing.replace(selected, replacement);
        drawing.setSettings(settings);
    }

    public void changeSettings(Settings settings) {
        settings.validate();
        history.remember(drawing);
        drawing.setSettings(settings);
    }

    public void clear() {
        if (drawing.getShapes().isEmpty()) return;
        history.remember(drawing);
        drawing.clear();
        selected = -1;
    }

    public void duplicateSelected() {
        if (getSelected() == null) return;
        Shape copy = getSelected().copy();
        copy.move(20, 20);
        history.remember(drawing);
        drawing.add(copy);
        selected = drawing.getShapes().size() - 1;
    }

    public void newDrawing() {
        drawing = new Drawing();
        history.clear();
        selected = -1;
        endGesture();
    }

    public void open(Drawing drawing) {
        this.drawing = drawing;
        history.clear();
        selected = -1;
        endGesture();
    }

    public void undo() { drawing = history.undo(drawing); selected = -1; endGesture(); }
    public void redo() { drawing = history.redo(drawing); selected = -1; endGesture(); }
}
