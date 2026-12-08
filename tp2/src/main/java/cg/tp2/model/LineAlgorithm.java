package cg.tp2.model;

/** Algoritmo usado para retas de 1 pixel no modo sem antialiasing. (Do TP1.) */
public enum LineAlgorithm {
    DDA("DDA"),
    BRESENHAM("Bresenham");

    private final String label;

    LineAlgorithm(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
