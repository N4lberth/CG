package cg.tp2.algorithms.rasterization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cg.tp2.algorithms.geometry.Contour;
import cg.tp2.algorithms.geometry.Region;
import cg.tp2.algorithms.geometry.RegionBuilder;
import cg.tp2.model.Point;
import cg.tp2.raster.RasterImage;
import org.junit.jupiter.api.Test;

class ScanlineFillTest {

    private static final int BLACK = 0xFF000000;

    private static Region rect(double x0, double y0, double x1, double y1) {
        return Region.of(new Contour(new double[] {x0, x1, x1, x0}, new double[] {y0, y0, y1, y1}).oriented(true));
    }

    private static int countBlack(RasterImage image) {
        int count = 0;
        for (int c : image.data()) {
            if (c == BLACK) {
                count++;
            }
        }
        return count;
    }

    @Test
    void rectangleOnPixelBordersFillsExactlyItsPixels() {
        RasterImage image = new RasterImage(10, 10, RasterImage.WHITE);
        long painted = ScanlineFill.fill(rect(2, 1, 6, 4), image, BLACK);
        assertEquals(12, painted);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                boolean inside = x >= 2 && x < 6 && y >= 1 && y < 4;
                assertEquals(inside ? BLACK : RasterImage.WHITE, image.get(x, y), "pixel " + x + "," + y);
            }
        }
    }

    @Test
    void pixelIsPaintedOnlyWhenItsCenterIsInside() {
        RasterImage image = new RasterImage(10, 10, RasterImage.WHITE);
        // cobre 0,4 do pixel 1 (centro 1,5 fora) e 0,6 do pixel 4 (centro 4,5 dentro)
        ScanlineFill.fill(rect(1.6, 0, 4.6, 1), image, BLACK);
        assertEquals(RasterImage.WHITE, image.get(1, 0));
        assertEquals(BLACK, image.get(2, 0));
        assertEquals(BLACK, image.get(4, 0));
        assertEquals(RasterImage.WHITE, image.get(5, 0));
    }

    @Test
    void adjacentPolygonsSharingAnEdgeNeitherOverlapNorLeaveGaps() {
        // Dois triângulos que formam um quadrado: cada pixel é pintado exatamente uma vez
        RasterImage a = new RasterImage(20, 20, RasterImage.WHITE);
        RasterImage b = new RasterImage(20, 20, RasterImage.WHITE);
        Region t1 = Region.of(new Contour(new double[] {1, 17, 1}, new double[] {1, 1, 13}).oriented(true));
        Region t2 = Region.of(new Contour(new double[] {17, 17, 1}, new double[] {1, 13, 13}).oriented(true));
        long n1 = ScanlineFill.fill(t1, a, BLACK);
        long n2 = ScanlineFill.fill(t2, b, BLACK);
        assertEquals(16 * 12, n1 + n2);
        for (int i = 0; i < a.data().length; i++) {
            assertTrue(!(a.data()[i] == BLACK && b.data()[i] == BLACK), "pixel pintado duas vezes");
        }
    }

    @Test
    void holeOfARingStaysEmpty() {
        RasterImage image = new RasterImage(40, 40, RasterImage.WHITE);
        ScanlineFill.fill(RegionBuilder.circleStroke(new Point(20, 20), 12, 4), image, BLACK);
        assertEquals(RasterImage.WHITE, image.get(20, 20)); // centro (buraco)
        assertEquals(BLACK, image.get(32, 20));             // sobre o anel
        assertEquals(RasterImage.WHITE, image.get(39, 20)); // fora
    }

    @Test
    void paintedPixelsApproximateTheArea() {
        RasterImage image = new RasterImage(200, 200, RasterImage.WHITE);
        Region disk = Region.of(RegionBuilder.circleContour(new Point(100, 100), 60));
        ScanlineFill.fill(disk, image, BLACK);
        double area = Math.PI * 60 * 60;
        assertEquals(area, countBlack(image), area * 0.01);
    }

    @Test
    void regionPartlyOutsideTheImageIsClipped() {
        RasterImage image = new RasterImage(10, 10, RasterImage.WHITE);
        long painted = ScanlineFill.fill(rect(-5, -5, 3, 3), image, BLACK);
        assertEquals(9, painted);
        assertEquals(9, countBlack(image));
    }
}
