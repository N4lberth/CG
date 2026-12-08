package cg.tp2.model;

import java.util.List;

/** Circunferência (ou disco, se preenchida) definida por centro e raio. */
public record Circle(Point center, double radius, Style style) implements Shape {

    public Circle {
        if (radius < 0) {
            throw new IllegalArgumentException("Raio negativo");
        }
    }

    @Override
    public Circle withStyle(Style style) {
        return new Circle(center, radius, style);
    }

    @Override
    public List<Point> controlPoints() {
        return List.of(center);
    }

    @Override
    public String toString() {
        return String.format("Circunferência centro %s raio %.1f%s", center, radius,
                style.filled() ? " preenchida" : "");
    }
}
