package cg.tp2.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Cena de demonstração, montada para evidenciar o aliasing:
 * retas quase horizontais e quase verticais (degraus longos), um leque de
 * retas (todas as inclinações), circunferências concêntricas, polígonos
 * côncavos e preenchidos, uma cunha fina e discos pequenos (detalhes menores
 * que um pixel em resoluções baixas).
 *
 * Coordenadas do mundo: x ∈ [−200, 200], y ∈ [−150, 150].
 */
public final class SampleScene {

    private SampleScene() {
    }

    public static List<Shape> create() {
        List<Shape> shapes = new ArrayList<>();
        Style stroke = Style.DEFAULT;

        // Retas quase horizontal e quase vertical
        shapes.add(new Line(new Point(-190, 140), new Point(190, 128), stroke));
        shapes.add(new Line(new Point(180, -140), new Point(170, 115), stroke));

        // Leque de 16 retas partindo do mesmo ponto
        Point fanCenter = new Point(-115, 45);
        for (int i = 0; i < 16; i++) {
            double angle = 2 * Math.PI * i / 16;
            shapes.add(new Line(fanCenter,
                    new Point(fanCenter.x() + 75 * Math.cos(angle), fanCenter.y() + 75 * Math.sin(angle)), stroke));
        }

        // Circunferências concêntricas
        for (int r = 12; r <= 48; r += 12) {
            shapes.add(new Circle(new Point(-115, -95), r, stroke));
        }

        // Estrela preenchida (polígono côncavo de 10 vértices)
        shapes.add(new Polygon(star(new Point(105, 55), 60, 24, 5), Style.strokeAndFill(Style.BLACK, Style.GRAY)));

        // Disco preenchido com contorno
        shapes.add(new Circle(new Point(105, -85), 45, Style.strokeAndFill(Style.BLACK, Style.GRAY)));

        // Polígono côncavo (seta) só com contorno
        shapes.add(new Polygon(List.of(
                new Point(-30, 100), new Point(20, 100), new Point(38, 70),
                new Point(20, 40), new Point(-30, 40), new Point(-12, 70)), stroke));

        // Discos pequenos, de raios crescentes
        double[] radii = {2, 3.5, 5, 7};
        double[] xs = {-25, -8, 12, 34};
        for (int i = 0; i < radii.length; i++) {
            shapes.add(new Circle(new Point(xs[i], 15), radii[i], Style.fill(Style.BLACK)));
        }

        // Cunha fina preenchida (triângulo quase degenerado)
        shapes.add(new Polygon(List.of(
                new Point(-40, -140), new Point(40, -10), new Point(-25, -140)), Style.fill(Style.BLACK)));

        return shapes;
    }

    /** Estrela de {@code points} pontas, alternando raio externo e interno, com uma ponta para cima. */
    public static List<Point> star(Point center, double outer, double inner, int points) {
        List<Point> vertices = new ArrayList<>();
        for (int i = 0; i < 2 * points; i++) {
            double radius = i % 2 == 0 ? outer : inner;
            double angle = Math.PI / 2 + Math.PI * i / points;
            vertices.add(new Point(center.x() + radius * Math.cos(angle), center.y() + radius * Math.sin(angle)));
        }
        return vertices;
    }
}
