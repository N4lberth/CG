package cg.tp2.algorithms.antialiasing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import cg.tp2.algorithms.geometry.Contour;
import cg.tp2.algorithms.geometry.Region;
import cg.tp2.algorithms.geometry.RegionBuilder;
import cg.tp2.model.Point;
import cg.tp2.model.SampleScene;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AreaSamplingTest {

    private static Map<Long, Double> coverage(Region region, int w, int h) {
        Map<Long, Double> map = new HashMap<>();
        AreaSampling.computeCoverage(region, w, h, (x, y, c) -> map.put(((long) y << 32) | x, c));
        return map;
    }

    private static double at(Map<Long, Double> map, int x, int y) {
        return map.getOrDefault(((long) y << 32) | x, 0.0);
    }

    private static double total(Map<Long, Double> map) {
        return map.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    @Test
    void halfCoveredPixelGetsHalfIntensity() {
        Region half = Region.of(new Contour(new double[] {0, 0.5, 0.5, 0}, new double[] {0, 0, 1, 1}).oriented(true));
        assertEquals(0.5, at(coverage(half, 4, 4), 0, 0), 1e-12);
    }

    @Test
    void diagonalThroughPixelCoversHalf() {
        // triângulo (0,0) (4,0) (0,4): a hipotenusa corta os pixels da diagonal pela metade
        Region tri = Region.of(new Contour(new double[] {0, 4, 0}, new double[] {0, 0, 4}).oriented(true));
        Map<Long, Double> map = coverage(tri, 8, 8);
        assertEquals(1.0, at(map, 0, 0), 1e-12);
        assertEquals(0.5, at(map, 1, 2), 1e-12);
        assertEquals(0.5, at(map, 3, 0), 1e-12);
        assertEquals(0.0, at(map, 3, 3), 1e-12);
    }

    @Test
    void sumOfCoveragesEqualsTheExactArea() {
        Region star = RegionBuilder.polygonFill(SampleScene.star(new Point(50.3, 40.7), 30, 12, 5));
        assertEquals(star.area(), total(coverage(star, 100, 100)), 1e-9);
    }

    @Test
    void holesAreSubtracted() {
        Region ring = RegionBuilder.circleStroke(new Point(30.25, 30.5), 15, 3);
        Map<Long, Double> map = coverage(ring, 64, 64);
        assertEquals(ring.area(), total(map), 1e-9);
        assertEquals(0.0, at(map, 30, 30), 1e-12); // centro do anel
    }

    @Test
    void coverageIsAlwaysBetweenZeroAndOne() {
        Region star = RegionBuilder.polygonStroke(SampleScene.star(new Point(20, 20), 15, 6, 5), 2.5);
        coverage(star, 40, 40).values().forEach(c -> {
            if (c < 0 || c > 1 + 1e-12) {
                throw new AssertionError("cobertura fora de [0,1]: " + c);
            }
        });
    }

    @Test
    void partOutsideTheImageIsIgnored() {
        Region big = Region.of(new Contour(new double[] {-5, 5.5, 5.5, -5}, new double[] {-5, -5, 2, 2}).oriented(true));
        assertEquals(5.5 * 2, total(coverage(big, 10, 10)), 1e-12);
    }
}
