package cg.tp2.render;

import cg.tp2.algorithms.antialiasing.AreaSampling;
import cg.tp2.algorithms.antialiasing.Supersampling;
import cg.tp2.algorithms.geometry.RegionBuilder;
import cg.tp2.model.Shape;
import cg.tp2.model.Style;
import cg.tp2.raster.RasterImage;
import cg.tp2.raster.Viewport;
import java.util.List;

/**
 * Gera a imagem da cena com a técnica escolhida. Fundo sempre branco; as
 * figuras são desenhadas na ordem da lista (as últimas ficam por cima).
 *
 * <ul>
 *   <li><b>Sem antialiasing</b>: rasterização direta na resolução final.</li>
 *   <li><b>Superamostragem</b>: a mesma rasterização numa imagem k vezes maior
 *       (viewport e espessura multiplicadas por k), seguida da redução filtrada.</li>
 *   <li><b>Amostragem por área</b>: na resolução final, cada pixel recebe a cor
 *       na proporção exata da sua área coberta pela figura.</li>
 * </ul>
 */
public class SceneRenderer {

    /** Limite de amostras da superamostragem (≈ 256 MB na imagem de alta resolução). */
    public static final long MAX_SUPERSAMPLES = 64_000_000L;

    private final AliasedRasterizer aliased = new AliasedRasterizer();

    public RenderResult render(List<Shape> shapes, RenderSettings settings) {
        long start = System.nanoTime();
        RenderOutput output = switch (settings.mode()) {
            case NONE -> renderAliased(shapes, settings);
            case SUPERSAMPLING -> renderSupersampled(shapes, settings);
            case AREA -> renderArea(shapes, settings);
        };
        long elapsed = System.nanoTime() - start;
        return new RenderResult(output.image, elapsed, output.samples, settings);
    }

    private record RenderOutput(RasterImage image, long samples) {
    }

    private RenderOutput renderAliased(List<Shape> shapes, RenderSettings s) {
        RasterImage image = new RasterImage(s.width(), s.height(), RasterImage.WHITE);
        Viewport viewport = new Viewport(s.width(), s.height());
        for (Shape shape : shapes) {
            aliased.draw(shape, viewport, image, s.strokeWidth(), true, s.lineAlgorithm());
        }
        return new RenderOutput(image, (long) s.width() * s.height());
    }

    private RenderOutput renderSupersampled(List<Shape> shapes, RenderSettings s) {
        int k = s.factor();
        long samples = (long) s.width() * s.height() * k * k;
        if (samples > MAX_SUPERSAMPLES) {
            throw new IllegalArgumentException(String.format(
                    "Superamostragem muito grande: %d×%d com k = %d exige %,d amostras (limite %,d). "
                            + "Reduza a resolução ou o fator.",
                    s.width(), s.height(), k, samples, MAX_SUPERSAMPLES));
        }
        // 1) rasteriza sem antialiasing numa imagem (k·W) × (k·H)
        RasterImage high = new RasterImage(s.width() * k, s.height() * k, RasterImage.WHITE);
        Viewport viewport = new Viewport(high.width(), high.height());
        for (Shape shape : shapes) {
            // A espessura é dada em pixels finais: na imagem grande ela vale k vezes mais.
            aliased.draw(shape, viewport, high, s.strokeWidth() * k, false, s.lineAlgorithm());
        }
        // 2) reduz para W × H fazendo a média das amostras de cada pixel
        RasterImage image = Supersampling.downsample(high, k, s.filter());
        return new RenderOutput(image, samples);
    }

    private RenderOutput renderArea(List<Shape> shapes, RenderSettings s) {
        RasterImage image = new RasterImage(s.width(), s.height(), RasterImage.WHITE);
        Viewport viewport = new Viewport(s.width(), s.height());
        long evaluated = (long) s.width() * s.height();
        for (Shape shape : shapes) {
            Style style = shape.style();
            if (style.filled() && shape.isClosed()) {
                evaluated += AreaSampling.fill(RegionBuilder.fill(shape, viewport), image, style.fillColor());
            }
            if (style.stroked() || !shape.isClosed()) {
                evaluated += AreaSampling.fill(RegionBuilder.stroke(shape, viewport, s.strokeWidth()),
                        image, style.strokeColor());
            }
        }
        return new RenderOutput(image, evaluated);
    }
}
