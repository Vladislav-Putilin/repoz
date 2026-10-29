package com.example.repoz2;

/** Создание конкретных кистей вынесено из редактора и холста. */
public class PixelFactory {
    public Pixel create(Tool tool, double x, double y, double size, String color) {
        if (tool == null) throw new IllegalArgumentException("Инструмент не выбран");
        return switch (tool) {
            case POINT -> new Point(x, y, size, color);
            case CIRCLE -> new Circle(x, y, size, color);
            case SQUARE -> new Square(x, y, size, color);
            default -> throw new IllegalArgumentException("Это не растровый инструмент");
        };
    }
}
