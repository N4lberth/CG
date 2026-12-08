package cg.tp2.ui.tools;

import cg.tp2.model.Circle;
import cg.tp2.model.Line;
import cg.tp2.model.Point;
import cg.tp2.model.Polygon;
import cg.tp2.model.Shape;
import cg.tp2.ui.Editor;
import java.util.List;

/**
 * Clique sobre uma figura para selecioná-la (a de cima, se houver várias).
 * Conta como "sobre" a figura: perto do contorno ou, se for preenchida, dentro dela.
 */
public class SelectTool implements Tool {

    /** Tolerância do clique, em pixels da tela. */
    private static final double TOLERANCE = 6;

    private final Editor editor;

    public SelectTool(Editor editor) {
        this.editor = editor;
    }

    @Override
    public String name() {
        return "Selecionar";
    }

    @Override
    public String hint() {
        return editor.selected() == null
                ? "Clique sobre uma figura para selecioná-la."
                : "Selecionada: " + editor.selected() + ". Use o painel \"Figuras\" para remover ou preencher.";
    }

    @Override
    public void mousePressed(Point point, boolean primary) {
        if (!primary) {
            editor.select(null);
            return;
        }
        double tolerance = editor.screenDistanceToWorld(TOLERANCE);
        List<Shape> shapes = editor.shapes();
        for (int i = shapes.size() - 1; i >= 0; i--) {
            if (hits(shapes.get(i), point, tolerance)) {
                editor.select(shapes.get(i));
                return;
            }
        }
        editor.select(null);
    }

    static boolean hits(Shape shape, Point p, double tolerance) {
        return switch (shape) {
            case Line line -> distanceToSegment(p, line.start(), line.end()) <= tolerance;
            case Circle circle -> {
                double d = p.distanceTo(circle.center());
                yield Math.abs(d - circle.radius()) <= tolerance || (circle.style().filled() && d <= circle.radius());
            }
            case Polygon polygon -> {
                List<Point> v = polygon.vertices();
                for (int i = 0; i < v.size(); i++) {
                    if (distanceToSegment(p, v.get(i), v.get((i + 1) % v.size())) <= tolerance) {
                        yield true;
                    }
                }
                yield polygon.style().filled() && contains(v, p);
            }
        };
    }

    private static double distanceToSegment(Point p, Point a, Point b) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double lengthSquared = dx * dx + dy * dy;
        double t = lengthSquared == 0 ? 0
                : Math.max(0, Math.min(1, ((p.x() - a.x()) * dx + (p.y() - a.y()) * dy) / lengthSquared));
        return p.distanceTo(new Point(a.x() + t * dx, a.y() + t * dy));
    }

    /** Ponto em polígono pela regra par-ímpar (lançamento de raio), como no TP1. */
    private static boolean contains(List<Point> v, Point p) {
        boolean inside = false;
        for (int i = 0, j = v.size() - 1; i < v.size(); j = i++) {
            Point a = v.get(i);
            Point b = v.get(j);
            if ((a.y() > p.y()) != (b.y() > p.y())) {
                double xAtY = a.x() + (p.y() - a.y()) * (b.x() - a.x()) / (b.y() - a.y());
                if (p.x() < xAtY) {
                    inside = !inside;
                }
            }
        }
        return inside;
    }
}
