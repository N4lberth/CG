package cg.tp2.algorithms.geometry;

import java.util.List;

/**
 * Região do plano formada por um ou mais contornos, sempre com orientação
 * normalizada: contornos externos com área positiva e buracos com área
 * negativa. Assim:
 * <ul>
 *   <li>a área da região é a soma das áreas com sinal (usada na amostragem por área);</li>
 *   <li>a regra par-ímpar dá o mesmo interior (usada no preenchimento por varredura).</li>
 * </ul>
 * Exemplos: um polígono preenchido é 1 contorno; o traçado de uma
 * circunferência é um anel (contorno externo + buraco interno).
 */
public record Region(List<Contour> contours) {

    public Region {
        contours = List.copyOf(contours);
    }

    public static Region of(Contour... contours) {
        return new Region(List.of(contours));
    }

    public double area() {
        return contours.stream().mapToDouble(Contour::signedArea).sum();
    }

    public boolean isEmpty() {
        return contours.isEmpty();
    }

    /** Caixa envolvente: {minX, minY, maxX, maxY}. */
    public double[] bounds() {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (Contour c : contours) {
            for (int i = 0; i < c.size(); i++) {
                minX = Math.min(minX, c.xs()[i]);
                maxX = Math.max(maxX, c.xs()[i]);
                minY = Math.min(minY, c.ys()[i]);
                maxY = Math.max(maxY, c.ys()[i]);
            }
        }
        return new double[] {minX, minY, maxX, maxY};
    }
}
