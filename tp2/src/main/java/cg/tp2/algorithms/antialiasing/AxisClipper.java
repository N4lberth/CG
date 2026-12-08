package cg.tp2.algorithms.antialiasing;

/**
 * Recorte de Sutherland–Hodgman contra um semiplano alinhado aos eixos
 * (x ≥ c, x ≤ c, y ≥ c ou y ≤ c).
 *
 * Percorre as arestas P→Q do polígono e, para cada uma, aplica os 4 casos:
 * <pre>
 *   P dentro, Q dentro  → emite Q
 *   P dentro, Q fora    → emite a interseção
 *   P fora,   Q dentro  → emite a interseção e Q
 *   P fora,   Q fora    → não emite nada
 * </pre>
 * Recortar sucessivamente contra os 4 lados de um pixel dá a parte do
 * polígono que cai dentro do pixel. Funciona também para polígonos côncavos
 * (o resultado pode ter arestas degeneradas sobre a borda, que não alteram a área).
 *
 * Para evitar alocar memória a cada pixel, os vértices ficam em buffers
 * reaproveitáveis ({@link Buffer}).
 */
final class AxisClipper {

    private AxisClipper() {
    }

    /** Lista de vértices reaproveitável. */
    static final class Buffer {
        double[] xs;
        double[] ys;
        int size;

        Buffer(int capacity) {
            xs = new double[Math.max(4, capacity)];
            ys = new double[Math.max(4, capacity)];
        }

        void clear() {
            size = 0;
        }

        void add(double x, double y) {
            if (size == xs.length) {
                xs = java.util.Arrays.copyOf(xs, size * 2);
                ys = java.util.Arrays.copyOf(ys, size * 2);
            }
            xs[size] = x;
            ys[size] = y;
            size++;
        }

        void copyFrom(double[] srcX, double[] srcY, int n) {
            clear();
            for (int i = 0; i < n; i++) {
                add(srcX[i], srcY[i]);
            }
        }

        /** Área com sinal (fórmula do laço). */
        double signedArea() {
            double twice = 0;
            for (int i = 0, j = size - 1; i < size; j = i++) {
                twice += xs[j] * ys[i] - xs[i] * ys[j];
            }
            return twice / 2;
        }
    }

    /**
     * Recorta {@code in} contra o semiplano e grava em {@code out}.
     *
     * @param onX         true: a fronteira é vertical (x = c); false: horizontal (y = c)
     * @param c           posição da fronteira
     * @param keepGreater true: mantém o lado ≥ c; false: mantém o lado ≤ c
     */
    static void clip(Buffer in, Buffer out, boolean onX, double c, boolean keepGreater) {
        out.clear();
        int n = in.size;
        if (n == 0) {
            return;
        }
        double px = in.xs[n - 1];
        double py = in.ys[n - 1];
        boolean pInside = inside(onX ? px : py, c, keepGreater);
        for (int i = 0; i < n; i++) {
            double qx = in.xs[i];
            double qy = in.ys[i];
            boolean qInside = inside(onX ? qx : qy, c, keepGreater);
            if (pInside != qInside) {
                // interseção da aresta PQ com a fronteira
                if (onX) {
                    double t = (c - px) / (qx - px);
                    out.add(c, py + t * (qy - py));
                } else {
                    double t = (c - py) / (qy - py);
                    out.add(px + t * (qx - px), c);
                }
            }
            if (qInside) {
                out.add(qx, qy);
            }
            px = qx;
            py = qy;
            pInside = qInside;
        }
    }

    private static boolean inside(double value, double c, boolean keepGreater) {
        return keepGreater ? value >= c : value <= c;
    }
}
