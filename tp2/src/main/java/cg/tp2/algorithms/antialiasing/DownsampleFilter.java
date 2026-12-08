package cg.tp2.algorithms.antialiasing;

/**
 * Filtro de reconstrução usado para reduzir a imagem superamostrada.
 * A função peso recebe a distância d (em pixels da imagem final) entre a
 * amostra e o centro do pixel.
 */
public enum DownsampleFilter {

    /** Média simples das k × k amostras do pixel: peso 1 se |d| &lt; 0,5. */
    BOX("Caixa (média simples)", 0.5) {
        @Override
        public double weight(double d) {
            return Math.abs(d) < 0.5 ? 1 : 0;
        }
    },

    /**
     * Média ponderada com filtro tenda (triangular): peso 1 − |d|, raio de 1 pixel.
     * Amostras próximas do centro pesam mais e as dos vizinhos também contribuem.
     */
    TENT("Tenda (média ponderada)", 1.0) {
        @Override
        public double weight(double d) {
            return Math.max(0, 1 - Math.abs(d));
        }
    },

    /** Média ponderada gaussiana: peso e^(−d²/2σ²), σ = 0,5 pixel, raio de 1,5 pixel. */
    GAUSSIAN("Gaussiano (média ponderada)", 1.5) {
        @Override
        public double weight(double d) {
            double sigma = 0.5;
            return Math.abs(d) < 1.5 ? Math.exp(-d * d / (2 * sigma * sigma)) : 0;
        }
    };

    private final String label;
    private final double radius;

    DownsampleFilter(String label, double radius) {
        this.label = label;
        this.radius = radius;
    }

    /** Peso de uma amostra à distância d do centro do pixel (1D; o filtro 2D é separável). */
    public abstract double weight(double d);

    /** Raio de suporte do filtro, em pixels da imagem final. */
    public double radius() {
        return radius;
    }

    @Override
    public String toString() {
        return label;
    }
}
