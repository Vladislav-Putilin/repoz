package com.example.repoz2;

import java.io.Serial;
import java.io.Serializable;

public class Settings implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    public String backgroundColor = "#ffffff";
    public String brushColor = "#dc2626";
    public double brushSize = 12;
    public boolean fill = true;
    public String fillColor = "#93c5fd";
    public boolean border = true;
    public String borderColor = "#1e3a8a";
    public double borderWidth = 2;
    public boolean shadow = false;
    public String shadowColor = "#00000066";
    public double shadowX = 8, shadowY = 8;
    public boolean innerFrame = false;
    public String innerFrameColor = "#dc2626";
    public double innerFrameInset = 8;

    public void validate() {
        for (String color : new String[]{backgroundColor, brushColor, fillColor, borderColor, shadowColor, innerFrameColor}) {
            javafx.scene.paint.Color.web(color);
        }
        if (!Double.isFinite(brushSize) || brushSize < 1 || brushSize > 50
                || !Double.isFinite(borderWidth) || borderWidth < 1 || borderWidth > 20
                || !Double.isFinite(shadowX) || Math.abs(shadowX) > 50
                || !Double.isFinite(shadowY) || Math.abs(shadowY) > 50
                || !Double.isFinite(innerFrameInset) || innerFrameInset < 1 || innerFrameInset > 50) {
            throw new IllegalArgumentException("Неверные настройки");
        }
    }

    public Shape decorate(Polygon polygon) {
        Shape shape = polygon;
        if (fill) shape = new FillDecorator(shape, fillColor);
        if (border) shape = new BorderDecorator(shape, borderColor, borderWidth);
        if (shadow) shape = new ShadowDecorator(shape, shadowColor, shadowX, shadowY);
        if (innerFrame) shape = new InnerFrameDecorator(shape, innerFrameColor, innerFrameInset);
        return shape;
    }

    public Settings copy() {
        Settings result = new Settings();
        result.backgroundColor = backgroundColor;
        result.brushColor = brushColor;
        result.brushSize = brushSize;
        result.fill = fill;
        result.fillColor = fillColor;
        result.border = border;
        result.borderColor = borderColor;
        result.borderWidth = borderWidth;
        result.shadow = shadow;
        result.shadowColor = shadowColor;
        result.shadowX = shadowX;
        result.shadowY = shadowY;
        result.innerFrame = innerFrame;
        result.innerFrameColor = innerFrameColor;
        result.innerFrameInset = innerFrameInset;
        return result;
    }

    public static Settings from(Shape shape, Settings defaults) {
        Settings result = defaults.copy();
        result.fill = result.border = result.shadow = result.innerFrame = false;
        while (shape instanceof ShapeDecorator decorator) {
            if (decorator instanceof FillDecorator fill) {
                result.fill = true;
                result.fillColor = fill.getColor();
            } else if (decorator instanceof BorderDecorator border) {
                result.border = true;
                result.borderColor = border.getColor();
                result.borderWidth = border.getWidth();
            } else if (decorator instanceof InnerFrameDecorator frame) {
                result.innerFrame = true;
                result.innerFrameColor = frame.getColor();
                result.innerFrameInset = frame.getInset();
            } else if (decorator instanceof ShadowDecorator shadow) {
                result.shadow = true;
                result.shadowColor = shadow.getColor();
                result.shadowX = shadow.getOffsetX();
                result.shadowY = shadow.getOffsetY();
            }
            shape = decorator.getShape();
        }
        return result;
    }

    @Serial private void readObject(java.io.ObjectInputStream input) throws java.io.IOException, ClassNotFoundException {
        input.defaultReadObject();
        // В старых SER-файлах этих полей ещё не было.
        if (innerFrameColor == null) {
            innerFrameColor = "#dc2626";
            innerFrameInset = 8;
        }
    }
}
