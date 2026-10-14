package com.example.repoz2;

import java.io.Serializable;

public record Vertex(double x, double y) implements Serializable {
    public Vertex {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Координаты должны быть конечными числами");
        }
    }
}
