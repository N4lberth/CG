package cg.tp2.render;

import cg.tp2.algorithms.geometry.Region;
import cg.tp2.algorithms.geometry.RegionBuilder;
import cg.tp2.algorithms.rasterization.BresenhamCircle;
import cg.tp2.algorithms.rasterization.BresenhamLine;
import cg.tp2.algorithms.rasterization.DDALine;
import cg.tp2.algorithms.rasterization.LineRasterizer;
import cg.tp2.algorithms.rasterization.ScanlineFill;
import cg.tp2.model.Circle;
import cg.tp2.model.Line;
import cg.tp2.model.LineAlgorithm;
import cg.tp2.model.Point;
import cg.tp2.model.Polygon;
import cg.tp2.model.Shape;
import cg.tp2.model.Style;
import cg.tp2.raster.Pixel;
import cg.tp2.raster.RasterImage;
import cg.tp2.raster.Viewport;
import java.util.List;

/**
 * Rasterização SEM antialiasing (amostragem pontual: cada pixel é 100% da
 * cor ou não é pintado). É usada diretamente no modo "Sem antialiasing" e,
 * numa imagem k vezes maior, pela superamostragem.
 *
 * <ul>
 *   <li>Preenchimentos: varredura com ET/AET ({@link ScanlineFill}).</li>
 *   <li>Traçados de 1 pixel (só quando {@code thinStrokes} está ativo): retas por
 *       DDA ou Bresenham e circunferências por Bresenham, os algoritmos clássicos.</li>
 *   <li>Traçados mais grossos: a faixa do traçado é uma região poligonal
 *       ({@link RegionBuilder}) preenchida por varredura.</li>
 * </ul>
 */
public final class AliasedRasterizer {

    private final LineRasterizer dda = new DDALine();
    private final LineRasterizer bresenham = new BresenhamLine();
    private final BresenhamCircle bresenhamCircle = new BresenhamCircle();

    /**
     * Desenha a figura (preenchimento, depois contorno).
     *
     * @param strokeWidth espessura do traçado em pixels desta imagem
     * @param thinStrokes se verdadeiro, traçados com espessura ≤ 1 usam os
     *                    algoritmos de 1 pixel (DDA/Bresenham)
     */
    public void draw(Shape shape, Viewport viewport, RasterImage image, double strokeWidth,
                     boolean thinStrokes, LineAlgorithm lineAlgorithm) {
        Style style = shape.style();
        if (style.filled() && shape.isClosed()) {
            ScanlineFill.fill(RegionBuilder.fill(shape, viewport), image, style.fillColor());
        }
        if (style.stroked() || !shape.isClosed()) {
            if (thinStrokes && strokeWidth <= 1) {
                drawThin(shape, viewport, image, style.strokeColor(), lineAlgorithm);
            } else {
                Region stroke = RegionBuilder.stroke(shape, viewport, strokeWidth);
                ScanlineFill.fill(stroke, image, style.strokeColor());
            }
        }
    }

    /** Contorno de 1 pixel com uma cor qualquer (pré-visualização e destaque na interface). */
    public void drawThin(Shape shape, Viewport viewport, RasterImage image, int color, LineAlgorithm algorithm) {
        switch (shape) {
            case Line line -> drawLine(line.start(), line.end(), viewport, image, color, algorithm);
            case Polygon polygon -> {
                List<Point> v = polygon.vertices();
                for (int i = 0; i < v.size(); i++) {
                    drawLine(v.get(i), v.get((i + 1) % v.size()), viewport, image, color, algorithm);
                }
            }
            case Circle circle -> {
                Point c = viewport.toDevice(circle.center());
                int radius = (int) Math.round(viewport.toDeviceLength(circle.radius()));
                for (Pixel p : bresenhamCircle.rasterize(pixelIndex(c.x()), pixelIndex(c.y()), radius)) {
                    image.set(p.x(), p.y(), color);
                }
            }
        }
    }

    /** Os extremos são convertidos para o índice do pixel que os contém. */
    private void drawLine(Point a, Point b, Viewport viewport, RasterImage image, int color,
                          LineAlgorithm algorithm) {
        Point da = viewport.toDevice(a);
        Point db = viewport.toDevice(b);
        LineRasterizer rasterizer = algorithm == LineAlgorithm.DDA ? dda : bresenham;
        for (Pixel p : rasterizer.rasterize(pixelIndex(da.x()), pixelIndex(da.y()),
                pixelIndex(db.x()), pixelIndex(db.y()))) {
            image.set(p.x(), p.y(), color);
        }
    }

    private static int pixelIndex(double deviceCoordinate) {
        return (int) Math.floor(deviceCoordinate);
    }
}
