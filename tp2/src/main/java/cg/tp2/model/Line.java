package cg.tp2.model;

import java.util.List;

/** Segmento de reta entre dois pontos. Não tem interior, logo não é preenchido. */
public record Line(Point start, Point end, Style style) implements Shape {

    @Override
    public Line withStyle(Style style) {
        return new Line(start, end, style);
    }

    @Override
    public boolean isClosed() {
        return false;
    }

    @Override
    public List<Point> controlPoints() {
        return List.of(start, end);
    }

    @Override
    public String toString() {
        return "Reta " + start + " → " + end;
    }
}
