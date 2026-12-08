package cg.tp2.raster;

import java.util.Arrays;

/**
 * Matriz de pixels de largura × altura. Cada célula guarda uma cor ARGB
 * (0xAARRGGBB). A linha 0 é a de cima, como numa imagem PNG.
 *
 * O pixel (x, y) ocupa o quadrado [x, x+1] × [y, y+1] do espaço do
 * dispositivo; o seu centro é (x + 0,5; y + 0,5).
 */
public final class RasterImage {

    public static final int WHITE = 0xFFFFFFFF;
    public static final int TRANSPARENT = 0x00000000;

    private final int width;
    private final int height;
    private final int[] pixels; // pixels[y * width + x]

    public RasterImage(int width, int height, int background) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Dimensões da imagem devem ser positivas");
        }
        this.width = width;
        this.height = height;
        this.pixels = new int[Math.multiplyExact(width, height)];
        fill(background);
    }

    public void fill(int color) {
        Arrays.fill(pixels, color);
    }

    public boolean contains(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    /** Pinta o pixel com a cor. Pixels fora da imagem são ignorados. */
    public void set(int x, int y, int color) {
        if (contains(x, y)) {
            pixels[y * width + x] = color;
        }
    }

    public int get(int x, int y) {
        return pixels[y * width + x];
    }

    /**
     * Mistura a cor sobre o pixel com opacidade {@code alpha} ∈ [0, 1]
     * (composição "over"): resultado = cor·α + fundo·(1 − α), canal a canal.
     * É assim que a cobertura calculada pelo antialiasing vira intensidade.
     */
    public void blend(int x, int y, int color, double alpha) {
        if (!contains(x, y) || alpha <= 0) {
            return;
        }
        if (alpha >= 1) {
            pixels[y * width + x] = color;
            return;
        }
        int dst = pixels[y * width + x];
        int r = mix((color >> 16) & 0xFF, (dst >> 16) & 0xFF, alpha);
        int g = mix((color >> 8) & 0xFF, (dst >> 8) & 0xFF, alpha);
        int b = mix(color & 0xFF, dst & 0xFF, alpha);
        int a = mix(color >>> 24, dst >>> 24, alpha);
        pixels[y * width + x] = (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int mix(int src, int dst, double alpha) {
        return (int) Math.round(src * alpha + dst * (1 - alpha));
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** Acesso direto ao vetor de pixels (linha a linha), para cópia rápida e exportação. */
    public int[] data() {
        return pixels;
    }
}
