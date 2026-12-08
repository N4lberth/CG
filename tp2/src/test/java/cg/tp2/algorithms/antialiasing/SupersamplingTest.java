package cg.tp2.algorithms.antialiasing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import cg.tp2.raster.RasterImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SupersamplingTest {

    private static int gray(int argb) {
        return argb & 0xFF;
    }

    @ParameterizedTest
    @EnumSource(DownsampleFilter.class)
    void uniformImageKeepsItsColor(DownsampleFilter filter) {
        RasterImage high = new RasterImage(40, 32, 0xFF336699);
        RasterImage low = Supersampling.downsample(high, 4, filter);
        assertEquals(10, low.width());
        assertEquals(8, low.height());
        for (int c : low.data()) {
            assertEquals(0xFF336699, c);
        }
    }

    @Test
    void boxFilterIsTheAverageOfTheSamplesOfThePixel() {
        // pixel (1,0) com 6 das 16 amostras pretas → 255·10/16 ≈ 159
        RasterImage high = new RasterImage(12, 4, RasterImage.WHITE);
        int[][] black = {{4, 0}, {5, 0}, {6, 0}, {4, 1}, {5, 1}, {4, 2}};
        for (int[] s : black) {
            high.set(s[0], s[1], 0xFF000000);
        }
        RasterImage low = Supersampling.downsample(high, 4, DownsampleFilter.BOX);
        assertEquals(Math.round(255 * 10 / 16.0), gray(low.get(1, 0)));
        assertEquals(255, gray(low.get(0, 0))); // vizinhos não são afetados pela caixa
        assertEquals(255, gray(low.get(2, 0)));
    }

    @Test
    void weightedFiltersAlsoUseNeighbouringSamples() {
        RasterImage high = new RasterImage(12, 4, RasterImage.WHITE);
        for (int y = 0; y < 4; y++) {
            for (int x = 4; x < 8; x++) {
                high.set(x, y, 0xFF000000); // pixel do meio todo preto
            }
        }
        RasterImage tent = Supersampling.downsample(high, 4, DownsampleFilter.TENT);
        assert gray(tent.get(1, 0)) > 0;            // o centro clareia um pouco
        assert gray(tent.get(0, 0)) < 255;          // e o vizinho escurece um pouco
    }

    @ParameterizedTest
    @EnumSource(DownsampleFilter.class)
    void kernelWeightsAreSymmetricAndSumToOne(DownsampleFilter filter) {
        for (int k = 1; k <= 8; k++) {
            Supersampling.Kernel kernel = new Supersampling.Kernel(k, filter);
            double sum = 0;
            for (int i = 0; i < kernel.weights.length; i++) {
                sum += kernel.weights[i];
                assertEquals(kernel.weights[i], kernel.weights[kernel.weights.length - 1 - i], 1e-6);
            }
            assertEquals(1.0, sum, 1e-5);
        }
    }
}
