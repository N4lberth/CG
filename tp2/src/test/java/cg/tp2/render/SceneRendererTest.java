package cg.tp2.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cg.tp2.algorithms.antialiasing.DownsampleFilter;
import cg.tp2.model.SampleScene;
import cg.tp2.model.Shape;
import cg.tp2.raster.RasterImage;
import java.util.List;
import org.junit.jupiter.api.Test;

class SceneRendererTest {

    private final SceneRenderer renderer = new SceneRenderer();
    /** Cena só com preto (sem preenchimentos cinza), para medir a "tinta". */
    private final List<Shape> scene = SampleScene.create().stream()
            .filter(s -> !s.style().filled() || s.style().fillColor() == 0xFF000000)
            .toList();

    private RasterImage render(RenderSettings s) {
        return renderer.render(scene, s).image();
    }

    /** Quantidade de "tinta": soma de (1 − intensidade) de todos os pixels. */
    private static double ink(RasterImage image) {
        double sum = 0;
        for (int c : image.data()) {
            sum += 1 - (c & 0xFF) / 255.0;
        }
        return sum;
    }

    private static int distinctGrays(RasterImage image) {
        return (int) java.util.Arrays.stream(image.data()).map(c -> c & 0xFF).distinct().count();
    }

    @Test
    void backgroundIsWhiteAndSizeIsRespected() {
        RasterImage image = render(RenderSettings.defaults().withResolution(123, 77));
        assertEquals(123, image.width());
        assertEquals(77, image.height());
        assertEquals(RasterImage.WHITE, image.get(0, image.height() / 2));
    }

    @Test
    void withoutAntialiasingThereAreOnlyTwoColors() {
        assertEquals(2, distinctGrays(render(RenderSettings.defaults().withMode(AntialiasingMode.NONE))));
    }

    @Test
    void antialiasingProducesIntermediateTones() {
        RenderSettings base = RenderSettings.defaults();
        assertTrue(distinctGrays(render(base.withMode(AntialiasingMode.SUPERSAMPLING).withFactor(4))) > 10);
        assertTrue(distinctGrays(render(base.withMode(AntialiasingMode.AREA))) > 50);
    }

    @Test
    void supersamplingConvergesToAreaSampling() {
        RenderSettings base = RenderSettings.defaults().withStrokeWidth(1.5);
        double area = ink(render(base.withMode(AntialiasingMode.AREA)));
        double previousError = Double.MAX_VALUE;
        for (int k : new int[] {2, 8}) {
            double ssaa = ink(render(base.withMode(AntialiasingMode.SUPERSAMPLING)
                    .withFactor(k).withFilter(DownsampleFilter.BOX)));
            double error = Math.abs(ssaa - area) / area;
            assertTrue(error < previousError, "k=" + k + " erro " + error);
            previousError = error;
        }
        assertTrue(previousError < 0.01, "SSAA 8×8 deveria diferir menos de 1% da área exata");
    }

    @Test
    void tooManySamplesIsRejected() {
        RenderSettings huge = RenderSettings.defaults().withResolution(4000, 4000)
                .withMode(AntialiasingMode.SUPERSAMPLING).withFactor(16);
        assertThrows(IllegalArgumentException.class, () -> renderer.render(scene, huge));
    }
}
