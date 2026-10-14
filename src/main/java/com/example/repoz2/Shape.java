package com.example.repoz2;

import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import java.io.Serializable;

/** Общий тип растровых элементов, полигонов и декораторов. */
public interface Shape extends Serializable {
    void draw(GraphicsContext graphics);
    boolean contains(double x, double y);
    Rectangle2D bounds();
    void move(double dx, double dy);
    Shape copy(); // Прототип: независимая копия для истории изменений.
}
