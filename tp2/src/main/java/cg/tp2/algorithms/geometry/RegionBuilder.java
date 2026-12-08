package cg.tp2.algorithms.geometry;

import cg.tp2.model.Circle;
import cg.tp2.model.Line;
import cg.tp2.model.Point;
import cg.tp2.model.Polygon;
import cg.tp2.model.Shape;
import cg.tp2.raster.Viewport;
import java.util.ArrayList;
import java.util.List;

/**
 * Converte as primitivas da cena (coordenadas do mundo) nas regiões que
 * serão rasterizadas (coordenadas do dispositivo):
 *
 * <ul>
 *   <li><b>preenchimento</b>: o próprio polígono, ou o disco da circunferência;</li>
 *   <li><b>traçado de espessura w</b>: a faixa de largura w centrada no contorno —
 *       um retângulo para a reta, um anel poligonal para o polígono e um anel
 *       circular para a circunferência.</li>
 * </ul>
 *
 * Tratar o traçado como região é o que permite comparar as técnicas de
 * forma justa: sem antialiasing, com superamostragem e com amostragem por área
 * rasterizam exatamente a mesma forma ideal.
 */
public final class RegionBuilder {

    /** Erro máximo (em pixels) entre a circunferência ideal e o polígono que a aproxima. */
    private static final double CIRCLE_TOLERANCE = 0.01;
    private static final int MIN_CIRCLE_SEGMENTS = 16;
    private static final int MAX_CIRCLE_SEGMENTS = 4096;
    /** Limita o comprimento das quinas (miter) em ângulos muito agudos. */
    private static final double MITER_LIMIT = 4;

    private RegionBuilder() {
    }

    /** Região interior de uma figura fechada (vazia para retas). */
    public static Region fill(Shape shape, Viewport viewport) {
        return switch (shape) {
            case Line line -> new Region(List.of());
            case Polygon polygon -> polygonFill(toDevice(polygon.vertices(), viewport));
            case Circle circle -> Region.of(circleContour(
                    viewport.toDevice(circle.center()), viewport.toDeviceLength(circle.radius())));
        };
    }

    /** Região do traçado, com espessura {@code width} em pixels do dispositivo. */
    public static Region stroke(Shape shape, Viewport viewport, double width) {
        return switch (shape) {
            case Line line -> lineStroke(viewport.toDevice(line.start()), viewport.toDevice(line.end()), width);
            case Polygon polygon -> polygonStroke(toDevice(polygon.vertices(), viewport), width);
            case Circle circle -> circleStroke(
                    viewport.toDevice(circle.center()), viewport.toDeviceLength(circle.radius()), width);
        };
    }

    // ---------- reta ----------

    /**
     * Retângulo de largura w ao redor do segmento AB, prolongado w/2 em cada
     * ponta (como o pixel extremo desenhado pelo Bresenham).
     */
    public static Region lineStroke(Point a, Point b, double width) {
        double h = width / 2;
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double length = Math.hypot(dx, dy);
        double ux = length == 0 ? 1 : dx / length; // direção da reta
        double uy = length == 0 ? 0 : dy / length;
        double nx = -uy * h;                        // normal com comprimento h
        double ny = ux * h;
        double ax = a.x() - ux * h;
        double ay = a.y() - uy * h;
        double bx = b.x() + ux * h;
        double by = b.y() + uy * h;
        Contour quad = new Contour(
                new double[] {ax - nx, bx - nx, bx + nx, ax + nx},
                new double[] {ay - ny, by - ny, by + ny, ay + ny});
        return Region.of(quad.oriented(true));
    }

    // ---------- polígono ----------

    public static Region polygonFill(List<Point> vertices) {
        List<Point> clean = removeDuplicates(vertices);
        if (clean.size() < 3) {
            return new Region(List.of());
        }
        return Region.of(toContour(clean).oriented(true));
    }

    /**
     * Anel entre o polígono deslocado w/2 para fora e w/2 para dentro.
     *
     * Em cada vértice, as arestas vizinhas têm normais externas n1 e n2. O
     * vértice é deslocado na direção da bissetriz m = (n1 + n2)/|n1 + n2| por
     * h / (m · n1), de modo que as duas arestas deslocadas fiquem exatamente a
     * h de distância das originais (junção em quina, "miter").
     */
    public static Region polygonStroke(List<Point> vertices, double width) {
        List<Point> clean = removeDuplicates(vertices);
        if (clean.size() < 3) {
            return clean.size() == 2 ? lineStroke(clean.get(0), clean.get(1), width) : new Region(List.of());
        }
        Contour base = toContour(clean).oriented(true);
        int n = base.size();
        double[] xs = base.xs();
        double[] ys = base.ys();
        double h = width / 2;

        double[] outX = new double[n];
        double[] outY = new double[n];
        double[] inX = new double[n];
        double[] inY = new double[n];
        for (int i = 0; i < n; i++) {
            int prev = (i + n - 1) % n;
            int next = (i + 1) % n;
            double[] n1 = outwardNormal(xs[prev], ys[prev], xs[i], ys[i]);
            double[] n2 = outwardNormal(xs[i], ys[i], xs[next], ys[next]);
            double mx = n1[0] + n2[0];
            double my = n1[1] + n2[1];
            double mLength = Math.hypot(mx, my);
            if (mLength < 1e-9) { // aresta volta sobre si mesma: usa a normal da anterior
                mx = n1[0];
                my = n1[1];
                mLength = 1;
            }
            mx /= mLength;
            my /= mLength;
            double cos = Math.max(mx * n1[0] + my * n1[1], 1 / MITER_LIMIT);
            double d = h / cos;
            outX[i] = xs[i] + mx * d;
            outY[i] = ys[i] + my * d;
            inX[i] = xs[i] - mx * d;
            inY[i] = ys[i] - my * d;
        }
        Contour outer = new Contour(outX, outY).oriented(true);
        if (innerOffsetCollapsed(xs, ys, inX, inY)) {
            return Region.of(outer); // polígono mais fino que o traço: o buraco desaparece
        }
        return Region.of(outer, new Contour(inX, inY).oriented(false));
    }

    /**
     * O contorno interno é válido enquanto cada aresta deslocada mantém o
     * sentido da aresta original. Se alguma se inverte, o deslocamento passou
     * do "meio" do polígono (traço mais grosso que a figura) e não há buraco.
     */
    private static boolean innerOffsetCollapsed(double[] xs, double[] ys, double[] inX, double[] inY) {
        int n = xs.length;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double dot = (xs[j] - xs[i]) * (inX[j] - inX[i]) + (ys[j] - ys[i]) * (inY[j] - inY[i]);
            if (dot <= 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Normal unitária externa da aresta P→Q de um contorno com área positiva
     * (interior à esquerda da aresta): n = (dy, −dx) / |PQ|.
     */
    private static double[] outwardNormal(double px, double py, double qx, double qy) {
        double dx = qx - px;
        double dy = qy - py;
        double length = Math.hypot(dx, dy);
        return new double[] {dy / length, -dx / length};
    }

    // ---------- circunferência ----------

    /**
     * Polígono regular inscrito com N lados, N escolhido para que a flecha
     * (distância entre o arco e a corda), r·(1 − cos(π/N)), fique abaixo de
     * {@link #CIRCLE_TOLERANCE} pixel — visualmente idêntico à circunferência.
     */
    public static Contour circleContour(Point center, double radius) {
        int n = circleSegments(radius);
        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n;
            xs[i] = center.x() + radius * Math.cos(angle);
            ys[i] = center.y() + radius * Math.sin(angle);
        }
        return new Contour(xs, ys).oriented(true);
    }

    static int circleSegments(double radius) {
        if (radius <= CIRCLE_TOLERANCE) {
            return MIN_CIRCLE_SEGMENTS;
        }
        double n = Math.PI / Math.acos(1 - CIRCLE_TOLERANCE / radius);
        return (int) Math.min(MAX_CIRCLE_SEGMENTS, Math.max(MIN_CIRCLE_SEGMENTS, Math.ceil(n)));
    }

    /** Anel entre os raios r − w/2 e r + w/2. */
    public static Region circleStroke(Point center, double radius, double width) {
        double h = width / 2;
        Contour outer = circleContour(center, radius + h);
        if (radius - h <= 0) {
            return Region.of(outer);
        }
        return Region.of(outer, circleContour(center, radius - h).oriented(false));
    }

    // ---------- utilitários ----------

    private static List<Point> toDevice(List<Point> world, Viewport viewport) {
        return world.stream().map(viewport::toDevice).toList();
    }

    /** Remove vértices repetidos consecutivos (inclusive o último igual ao primeiro). */
    private static List<Point> removeDuplicates(List<Point> points) {
        List<Point> result = new ArrayList<>();
        for (Point p : points) {
            if (result.isEmpty() || result.get(result.size() - 1).distanceTo(p) > 1e-9) {
                result.add(p);
            }
        }
        while (result.size() > 1 && result.get(0).distanceTo(result.get(result.size() - 1)) <= 1e-9) {
            result.remove(result.size() - 1);
        }
        return result;
    }

    private static Contour toContour(List<Point> points) {
        double[] xs = new double[points.size()];
        double[] ys = new double[points.size()];
        for (int i = 0; i < points.size(); i++) {
            xs[i] = points.get(i).x();
            ys[i] = points.get(i).y();
        }
        return new Contour(xs, ys);
    }
}
