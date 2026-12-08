package cg.tp2.model;

/**
 * Aparência de uma primitiva: contorno (traçado) e preenchimento.
 * As cores estão no formato ARGB (0xAARRGGBB).
 *
 * @param stroked     desenha o contorno
 * @param strokeColor cor do contorno (preto por padrão, como pede o enunciado)
 * @param filled      preenche o interior (só para figuras fechadas)
 * @param fillColor   cor do preenchimento
 */
public record Style(boolean stroked, int strokeColor, boolean filled, int fillColor) {

    public static final int BLACK = 0xFF000000;
    public static final int GRAY = 0xFF9E9E9E;

    /** Traçado preto, sem preenchimento. */
    public static final Style DEFAULT = new Style(true, BLACK, false, GRAY);

    public static Style stroke(int color) {
        return new Style(true, color, false, GRAY);
    }

    public static Style fill(int color) {
        return new Style(false, BLACK, true, color);
    }

    public static Style strokeAndFill(int strokeColor, int fillColor) {
        return new Style(true, strokeColor, true, fillColor);
    }

    public Style withFilled(boolean value) {
        return new Style(stroked, strokeColor, value, fillColor);
    }

    public Style withStroked(boolean value) {
        return new Style(value, strokeColor, filled, fillColor);
    }
}
