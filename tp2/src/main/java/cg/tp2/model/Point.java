package cg.tp2.model;

/**
 * Ponto em coordenadas do mundo (cartesianas, origem no centro, eixo Y para cima).
 *
 * As coordenadas são {@code double}: a cena é descrita de forma contínua,
 * independente da resolução. A discretização só acontece na rasterização.
 * (Reaproveitado do TP1.)
 */
public record Point(double x, double y) {

    public double distanceTo(Point other) {
        return Math.hypot(other.x - x, other.y - y);
    }

    @Override
    public String toString() {
        return String.format("(%.1f, %.1f)", x, y);
    }
}
