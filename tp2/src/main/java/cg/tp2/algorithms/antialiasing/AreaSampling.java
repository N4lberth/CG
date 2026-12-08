package cg.tp2.algorithms.antialiasing;

import cg.tp2.algorithms.geometry.Contour;
import cg.tp2.algorithms.geometry.Region;
import cg.tp2.raster.RasterImage;

/**
 * Antialiasing por AMOSTRAGEM POR ÁREA (não ponderada), calculada de forma exata.
 *
 * <p>Em vez de testar um único ponto por pixel, considera-se o pixel como um
 * quadrado de área 1 e calcula-se a fração dele coberta pela primitiva:
 * <pre>
 *     intensidade(pixel) = área(região ∩ quadrado do pixel)
 * </pre>
 * Um pixel coberto pela metade recebe 50% da cor, misturada com o fundo.
 *
 * <p>Cálculo da área de interseção:
 * <ol>
 *   <li>Para cada linha de pixels j, cada contorno da região é recortado
 *       (Sutherland–Hodgman) contra a faixa j ≤ y ≤ j + 1. Isso reduz o trabalho:
 *       só sobram as poucas arestas que passam pela faixa.</li>
 *   <li>Para cada pixel i da faixa, o pedaço é recortado contra
 *       i ≤ x ≤ i + 1, o que resulta no polígono região ∩ pixel.</li>
 *   <li>A área desse polígono é obtida pela fórmula do laço (shoelace).
 *       Os buracos (ex.: o interior de um anel) têm área negativa e são
 *       descontados automaticamente.</li>
 * </ol>
 *
 * <p>O resultado é a cobertura exata, a menos de erros de ponto flutuante
 * (para uma região poligonal; circunferências são aproximadas por polígonos
 * com erro menor que 0,01 pixel). Equivale a uma superamostragem com
 * infinitas amostras e filtro caixa.
 */
public final class AreaSampling {

    private AreaSampling() {
    }

    /** Recebe a cobertura de cada pixel tocado pela região. */
    @FunctionalInterface
    public interface CoverageConsumer {
        void accept(int x, int y, double coverage);
    }

    /**
     * Mistura a cor sobre a imagem, em cada pixel, na proporção da área coberta.
     *
     * @return quantidade de pixels avaliados (custo do algoritmo)
     */
    public static long fill(Region region, RasterImage image, int color) {
        return computeCoverage(region, image.width(), image.height(),
                (x, y, coverage) -> image.blend(x, y, color, coverage));
    }

    /**
     * Calcula a cobertura de todos os pixels que a região toca, dentro de
     * uma imagem largura × altura.
     *
     * @return quantidade de pixels avaliados
     */
    public static long computeCoverage(Region region, int width, int height, CoverageConsumer consumer) {
        if (region.isEmpty()) {
            return 0;
        }
        double[] bounds = region.bounds();
        int firstRow = Math.max(0, (int) Math.floor(bounds[1]));
        int lastRow = Math.min(height - 1, (int) Math.ceil(bounds[3]) - 1);

        int count = region.contours().size();
        AxisClipper.Buffer[] pieces = new AxisClipper.Buffer[count];
        for (int k = 0; k < count; k++) {
            pieces[k] = new AxisClipper.Buffer(region.contours().get(k).size() + 4);
        }
        AxisClipper.Buffer source = new AxisClipper.Buffer(64);
        AxisClipper.Buffer temp = new AxisClipper.Buffer(64);
        AxisClipper.Buffer cell = new AxisClipper.Buffer(64);
        long evaluated = 0;

        for (int row = firstRow; row <= lastRow; row++) {
            // 1) recorta cada contorno contra a faixa row ≤ y ≤ row + 1
            double minX = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            for (int k = 0; k < count; k++) {
                Contour contour = region.contours().get(k);
                source.copyFrom(contour.xs(), contour.ys(), contour.size());
                AxisClipper.clip(source, temp, false, row, true);
                AxisClipper.clip(temp, pieces[k], false, row + 1, false);
                for (int v = 0; v < pieces[k].size; v++) {
                    minX = Math.min(minX, pieces[k].xs[v]);
                    maxX = Math.max(maxX, pieces[k].xs[v]);
                }
            }
            if (minX > maxX) {
                continue; // a região não toca esta linha
            }
            int firstColumn = Math.max(0, (int) Math.floor(minX));
            int lastColumn = Math.min(width - 1, (int) Math.ceil(maxX) - 1);

            // 2) e 3) para cada pixel da faixa: recorta em x e mede a área
            for (int column = firstColumn; column <= lastColumn; column++) {
                double area = 0;
                for (int k = 0; k < count; k++) {
                    if (pieces[k].size == 0) {
                        continue;
                    }
                    AxisClipper.clip(pieces[k], temp, true, column, true);
                    AxisClipper.clip(temp, cell, true, column + 1, false);
                    area += cell.signedArea();
                }
                evaluated++;
                double coverage = Math.min(1, area);
                if (coverage > 1e-6) {
                    consumer.accept(column, row, coverage);
                }
            }
        }
        return evaluated;
    }
}
