package cg.tp2.algorithms.rasterization;

import cg.tp2.algorithms.geometry.Contour;
import cg.tp2.algorithms.geometry.Region;
import cg.tp2.raster.RasterImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Preenchimento de polígonos por varredura (scan-line), com Tabela de Arestas
 * (ET) e Tabela de Arestas Ativas (AET).
 *
 * <p><b>Amostragem pontual:</b> um pixel é pintado se o seu CENTRO
 * (x + 0,5; y + 0,5) está dentro da região. Cada pixel é 100% pintado ou não
 * pintado — é exatamente essa decisão binária que produz o serrilhado
 * (aliasing) nas bordas.
 *
 * <p>Algoritmo:
 * <ol>
 *   <li>Para cada aresta não horizontal, guarda-se na ET: a primeira e a última
 *       linha de varredura que ela cruza, o x nessa primeira linha e o inverso
 *       da inclinação (dx/dy).</li>
 *   <li>Para cada linha y (de cima para baixo): entram na AET as arestas que
 *       começam em y, saem as que já terminaram, e a AET é ordenada por x.</li>
 *   <li>Regra par-ímpar: os pixels entre a 1ª e a 2ª interseção, entre a 3ª e a
 *       4ª, etc., estão dentro e são pintados.</li>
 *   <li>Cada aresta ativa avança para a próxima linha: x ← x + dx/dy
 *       (atualização incremental, sem recalcular a interseção).</li>
 * </ol>
 *
 * Uma aresta cobre as linhas cujo centro satisfaz yMin ≤ y + 0,5 &lt; yMax
 * (intervalo semiaberto), o que evita contar duas vezes um vértice
 * compartilhado por duas arestas.
 */
public final class ScanlineFill {

    private ScanlineFill() {
    }

    /** Entrada da Tabela de Arestas. */
    private static final class Edge {
        final int firstRow;   // primeira linha de varredura cruzada
        final int endRow;     // linha após a última (exclusiva)
        final double inverseSlope;
        double x;             // x da interseção com a linha atual

        Edge(int firstRow, int endRow, double x, double inverseSlope) {
            this.firstRow = firstRow;
            this.endRow = endRow;
            this.x = x;
            this.inverseSlope = inverseSlope;
        }
    }

    /**
     * Preenche a região com a cor dada.
     *
     * @return quantidade de pixels pintados
     */
    public static long fill(Region region, RasterImage image, int color) {
        List<Edge> edgeTable = buildEdgeTable(region, image.height());
        if (edgeTable.isEmpty()) {
            return 0;
        }
        edgeTable.sort(Comparator.comparingInt(e -> e.firstRow));

        int firstRow = Math.max(0, edgeTable.get(0).firstRow);
        int lastRow = Math.min(image.height(),
                edgeTable.stream().mapToInt(e -> e.endRow).max().orElse(0));

        List<Edge> active = new ArrayList<>();
        int next = 0; // próxima aresta da ET a entrar na AET
        long painted = 0;

        for (int row = firstRow; row < lastRow; row++) {
            // 1) arestas que começam nesta linha entram na AET
            //    (as que começam acima da imagem entram já posicionadas na 1ª linha visível)
            while (next < edgeTable.size() && Math.max(edgeTable.get(next).firstRow, firstRow) <= row) {
                Edge edge = edgeTable.get(next++);
                if (edge.firstRow < row) {
                    edge.x += edge.inverseSlope * (row - edge.firstRow);
                }
                active.add(edge);
            }
            // 2) arestas que já terminaram saem da AET
            final int y = row;
            active.removeIf(edge -> edge.endRow <= y);

            // 3) ordena por x e pinta os pares de interseções (regra par-ímpar)
            active.sort(Comparator.comparingDouble(e -> e.x));
            for (int k = 0; k + 1 < active.size(); k += 2) {
                painted += fillSpan(image, row, active.get(k).x, active.get(k + 1).x, color);
            }

            // 4) atualização incremental: x da próxima linha
            for (Edge edge : active) {
                edge.x += edge.inverseSlope;
            }
        }
        return painted;
    }

    /**
     * Monta a Tabela de Arestas. A linha de varredura {@code row} é amostrada
     * em y = row + 0,5; a aresta (y0..y1) cobre as linhas com
     * y0 ≤ row + 0,5 &lt; y1, isto é, row ∈ [⌈y0 − 0,5⌉, ⌈y1 − 0,5⌉).
     */
    private static List<Edge> buildEdgeTable(Region region, int height) {
        List<Edge> table = new ArrayList<>();
        for (Contour contour : region.contours()) {
            double[] xs = contour.xs();
            double[] ys = contour.ys();
            int n = contour.size();
            for (int i = 0, j = n - 1; i < n; j = i++) {
                double x0 = xs[j];
                double y0 = ys[j];
                double x1 = xs[i];
                double y1 = ys[i];
                if (y0 == y1) {
                    continue; // arestas horizontais não cruzam linhas de varredura
                }
                if (y0 > y1) { // garante y0 < y1 (aresta "de cima para baixo")
                    double t = x0; x0 = x1; x1 = t;
                    t = y0; y0 = y1; y1 = t;
                }
                int first = (int) Math.ceil(y0 - 0.5);
                int end = (int) Math.ceil(y1 - 0.5);
                if (first >= end || end <= 0 || first >= height) {
                    continue; // não cruza nenhum centro de linha visível
                }
                double inverseSlope = (x1 - x0) / (y1 - y0);
                double xAtFirstRow = x0 + (first + 0.5 - y0) * inverseSlope;
                table.add(new Edge(first, end, xAtFirstRow, inverseSlope));
            }
        }
        return table;
    }

    /** Pinta os pixels da linha cujos centros estão em [xLeft, xRight). */
    private static int fillSpan(RasterImage image, int row, double xLeft, double xRight, int color) {
        int from = Math.max(0, (int) Math.ceil(xLeft - 0.5));
        int to = Math.min(image.width(), (int) Math.ceil(xRight - 0.5)); // exclusivo
        for (int x = from; x < to; x++) {
            image.set(x, row, color);
        }
        return Math.max(0, to - from);
    }
}
