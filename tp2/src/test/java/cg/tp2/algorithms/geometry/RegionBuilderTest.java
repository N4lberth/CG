package cg.tp2.algorithms.geometry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cg.tp2.model.Point;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegionBuilderTest {

    @Test
    void lineStrokeIsARectangleWithSquareCaps() {
        Region r = RegionBuilder.lineStroke(new Point(0, 0), new Point(30, 40), 2);
        assertEquals((50 + 2) * 2, r.area(), 1e-9); // comprimento 50, prolongado 1 de cada lado
    }

    @Test
    void squareStrokeIsTheDifferenceOfTwoSquares() {
        List<Point> square = List.of(new Point(0, 0), new Point(10, 0), new Point(10, 10), new Point(0, 10));
        Region r = RegionBuilder.polygonStroke(square, 2);
        assertEquals(2, r.contours().size());
        assertEquals(12 * 12 - 8 * 8, r.area(), 1e-9);
    }

    @Test
    void orientationOfInputDoesNotMatter() {
        List<Point> cw = List.of(new Point(0, 0), new Point(0, 10), new Point(10, 10), new Point(10, 0));
        assertEquals(12 * 12 - 8 * 8, RegionBuilder.polygonStroke(cw, 2).area(), 1e-9);
        assertEquals(100, RegionBuilder.polygonFill(cw).area(), 1e-9);
    }

    @Test
    void circleStrokeAreaIsTheAnnulus() {
        Region r = RegionBuilder.circleStroke(new Point(5, 5), 20, 3);
        double expected = Math.PI * (21.5 * 21.5 - 18.5 * 18.5);
        assertEquals(expected, r.area(), expected * 0.001);
    }

    @Test
    void circlePolygonStaysWithinTolerance() {
        Contour c = RegionBuilder.circleContour(new Point(0, 0), 100);
        int n = c.size();
        // flecha (distância do arco ao meio da corda) ≤ 0,01 pixel
        double sagitta = 100 * (1 - Math.cos(Math.PI / n));
        assertTrue(sagitta <= 0.01 + 1e-12, "flecha " + sagitta);
    }

    @Test
    void thickStrokeOnTinyPolygonHasNoHole() {
        List<Point> tiny = List.of(new Point(0, 0), new Point(1, 0), new Point(0, 1));
        assertEquals(1, RegionBuilder.polygonStroke(tiny, 4).contours().size());
    }
}
