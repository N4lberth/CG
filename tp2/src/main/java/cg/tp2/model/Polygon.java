package cg.tp2.model;

import java.util.List;

/** Polígono fechado: a última aresta liga o último vértice ao primeiro. */
public record Polygon(List<Point> vertices, Style style) implements Shape {

    public Polygon {
        if (vertices.size() < 3) {
            throw new IllegalArgumentException("Um polígono precisa de pelo menos 3 vértices");
        }
        vertices = List.copyOf(vertices);
    }

    @Override
    public Polygon withStyle(Style style) {
        return new Polygon(vertices, style);
    }

    @Override
    public List<Point> controlPoints() {
        return vertices;
    }

    @Override
    public String toString() {
        return "Polígono (" + vertices.size() + " vértices)" + (style.filled() ? " preenchido" : "");
    }
}
