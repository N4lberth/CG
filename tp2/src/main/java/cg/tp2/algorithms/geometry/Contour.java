package cg.tp2.algorithms.geometry;

/**
 * Polígono fechado em coordenadas do dispositivo (pixels, contínuas),
 * guardado como dois vetores de coordenadas.
 */
public record Contour(double[] xs, double[] ys) {

    public Contour {
        if (xs.length != ys.length) {
            throw new IllegalArgumentException("Vetores de tamanhos diferentes");
        }
    }

    public int size() {
        return xs.length;
    }

    /**
     * Área com sinal pela fórmula do laço (shoelace):
     * A = ½ Σ (x_i · y_{i+1} − x_{i+1} · y_i).
     * O sinal indica a orientação dos vértices.
     */
    public double signedArea() {
        return signedArea(xs, ys, xs.length);
    }

    public static double signedArea(double[] xs, double[] ys, int n) {
        double twice = 0;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            twice += xs[j] * ys[i] - xs[i] * ys[j];
        }
        return twice / 2;
    }

    /** Mesmo contorno percorrido no sentido contrário (inverte o sinal da área). */
    public Contour reversed() {
        int n = xs.length;
        double[] rx = new double[n];
        double[] ry = new double[n];
        for (int i = 0; i < n; i++) {
            rx[i] = xs[n - 1 - i];
            ry[i] = ys[n - 1 - i];
        }
        return new Contour(rx, ry);
    }

    /** Contorno orientado com área positiva (positive = true) ou negativa. */
    public Contour oriented(boolean positive) {
        return (signedArea() >= 0) == positive ? this : reversed();
    }
}
